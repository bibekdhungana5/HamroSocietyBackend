package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.OpenVotingRequest;
import com.hamrosociety.dto.request.ProposalRequest;
import com.hamrosociety.dto.request.VoteRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.ProposalDetailResponse;
import com.hamrosociety.dto.response.ProposalResponse;
import com.hamrosociety.dto.response.VoteCountsResponse;
import com.hamrosociety.enums.NotificationType;
import com.hamrosociety.enums.ProposalStatus;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.enums.VoteChoice;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.ProposalMapper;
import com.hamrosociety.model.Proposal;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.Vote;
import com.hamrosociety.repository.ProposalRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.VoteRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.NotificationService;
import com.hamrosociety.service.Interface.NotificationService.Message;
import com.hamrosociety.service.Interface.ProposalService;
import com.hamrosociety.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProposalServiceImpl implements ProposalService {

    private final ProposalRepository proposalRepository;
    private final VoteRepository voteRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final NotificationService notificationService;
    private final ProposalMapper proposalMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProposalResponse> list(ProposalStatus status, int page, int size) {
        return PageResponse.of(proposalRepository
                .search(currentUser.societyId(), status, currentUser.isManager(), PageUtil.of(page, size))
                .map(proposalMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ProposalDetailResponse get(UUID proposalId) {
        Proposal proposal = proposalRepository.findByIdAndSocietyId(proposalId, currentUser.societyId())
                .filter(p -> currentUser.isManager() || p.getStatus() != ProposalStatus.DRAFT)
                .orElseThrow(() -> notFound());

        VoteChoice myVote = voteRepository.findByProposalIdAndMemberId(proposalId, currentUser.memberId())
                .map(Vote::getChoice)
                .orElse(null);
        boolean decided = proposal.getStatus() == ProposalStatus.APPROVED || proposal.getStatus() == ProposalStatus.REJECTED;
        return new ProposalDetailResponse(proposalMapper.toResponse(proposal), myVote, decided ? count(proposalId) : null);
    }

    @Override
    @Transactional
    public ProposalResponse create(ProposalRequest request) {
        Proposal proposal = new Proposal();
        proposal.setSociety(societyRepository.getReferenceById(currentUser.societyId()));
        proposal.setProposedBy(societyMemberRepository.getReferenceById(currentUser.memberId()));
        copy(proposal, request);
        return proposalMapper.toResponse(proposalRepository.save(proposal));
    }

    @Override
    @Transactional
    public ProposalResponse update(UUID proposalId, ProposalRequest request) {
        Proposal proposal = lockDraft(proposalId);
        copy(proposal, request);
        return proposalMapper.toResponse(proposal);
    }

    @Override
    @Transactional
    public ProposalResponse openVoting(UUID proposalId, OpenVotingRequest request) {
        Proposal proposal = lockDraft(proposalId);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = request.startsAt() == null || request.startsAt().isBefore(now) ? now : request.startsAt();
        if (!request.endsAt().isAfter(start)) {
            throw ApiException.badRequest("End time must be after the start time");
        }
        proposal.setVotingStartsAt(start);
        proposal.setVotingEndsAt(request.endsAt());
        proposal.setStatus(ProposalStatus.VOTING_OPEN);

        notificationService.notifySociety(currentUser.societyId(), new Message(NotificationType.VOTE,
                "Voting opened", proposal.getTitle(), "PROPOSAL", proposal.getId()));
        return proposalMapper.toResponse(proposal);
    }

    /** The proposal is locked, so a vote and the final count cannot happen at the same moment. */
    @Override
    @Transactional
    public void vote(UUID proposalId, VoteRequest request) {
        Proposal proposal = lock(proposalId);
        LocalDateTime now = LocalDateTime.now();
        if (proposal.getStatus() != ProposalStatus.VOTING_OPEN || !now.isBefore(proposal.getVotingEndsAt())) {
            throw ApiException.conflict("Voting is not open");
        }
        if (now.isBefore(proposal.getVotingStartsAt())) {
            throw ApiException.conflict("Voting has not started yet");
        }

        SocietyMember me = societyMemberRepository.findById(currentUser.memberId())
                .filter(member -> member.getRegistrationStatus() == RegistrationStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Only active members can vote"));
        if (voteRepository.existsByProposalIdAndMemberId(proposalId, me.getId())) {
            throw ApiException.conflict("You have already voted");
        }

        Vote vote = new Vote();
        vote.setProposal(proposal);
        vote.setMember(me);
        vote.setChoice(request.choice());
        vote.setVotedAt(now);
        voteRepository.save(vote);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findEndedVotings() {
        return proposalRepository.findEndedVotingIds(LocalDateTime.now());
    }

    @Override
    @Transactional
    public void decideResult(UUID proposalId) {
        Proposal proposal = proposalRepository.findByIdForUpdate(proposalId).orElseThrow(() -> notFound());
        if (proposal.getStatus() != ProposalStatus.VOTING_OPEN || proposal.getVotingEndsAt().isAfter(LocalDateTime.now())) {
            return;
        }
        VoteCountsResponse counts = count(proposalId);
        long activeMembers = societyMemberRepository.countActiveBySocietyId(proposal.getSociety().getId());
        proposal.setStatus(isApproved(counts, activeMembers, proposal.getQuorumPercent(), proposal.getApprovalPercent())
                ? ProposalStatus.APPROVED : ProposalStatus.REJECTED);
    }

    /** Multiplies instead of dividing, so nothing is lost by rounding. */
    private boolean isApproved(VoteCountsResponse counts, long activeMembers, int quorumPercent, int approvalPercent) {
        long decidingVotes = counts.inFavor() + counts.against();
        long allVotes = decidingVotes + counts.abstain();
        boolean quorumReached = allVotes * 100 >= activeMembers * quorumPercent;
        boolean enoughFor = counts.inFavor() * 100 >= decidingVotes * approvalPercent;
        return decidingVotes > 0 && quorumReached && enoughFor;
    }

    private VoteCountsResponse count(UUID proposalId) {
        return new VoteCountsResponse(
                voteRepository.countByProposalIdAndChoice(proposalId, VoteChoice.FOR),
                voteRepository.countByProposalIdAndChoice(proposalId, VoteChoice.AGAINST),
                voteRepository.countByProposalIdAndChoice(proposalId, VoteChoice.ABSTAIN));
    }

    private void copy(Proposal proposal, ProposalRequest request) {
        proposal.setTitle(request.title().trim());
        proposal.setDescription(request.description().trim());
        proposal.setEstimatedCost(request.estimatedCost());
        proposal.setQuorumPercent(request.quorumPercent());
        proposal.setApprovalPercent(request.approvalPercent());
    }

    private Proposal lockDraft(UUID proposalId) {
        Proposal proposal = lock(proposalId);
        if (proposal.getStatus() != ProposalStatus.DRAFT) {
            throw ApiException.conflict("Voting was already opened, so this proposal cannot change");
        }
        return proposal;
    }

    private Proposal lock(UUID proposalId) {
        return proposalRepository.findByIdAndSocietyIdForUpdate(proposalId, currentUser.societyId())
                .orElseThrow(() -> notFound());
    }

    private ApiException notFound() {
        return ApiException.notFound("Proposal");
    }
}
