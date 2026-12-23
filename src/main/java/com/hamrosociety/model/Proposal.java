package com.hamrosociety.model;

import com.hamrosociety.enums.ProposalStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor
@Entity
@Table(name = "proposals",
        indexes = @Index(name = "idx_proposals_status", columnList = "society_id, status"))
@Check(name = "chk_proposals_window", constraints = "voting_ends_at IS NULL OR voting_starts_at IS NULL OR voting_ends_at > voting_starts_at")
@Check(name = "chk_proposals_percent", constraints = "quorum_percent <= 100 AND approval_percent <= 100")
public class Proposal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "society_id")
    private Society society;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id")
    private Meeting meeting;

    @Column(length = 200, nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(precision = 12, scale = 2)
    private BigDecimal estimatedCost;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposed_by")
    private SocietyMember proposedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProposalStatus status = ProposalStatus.DRAFT;

    private LocalDateTime votingStartsAt;

    private LocalDateTime votingEndsAt;

    @Column(nullable = false)
    private Integer quorumPercent = 50;

    @Column(nullable = false)
    private Integer approvalPercent = 51;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
