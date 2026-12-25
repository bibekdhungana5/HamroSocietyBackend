package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.CreateInvoicesRequest;
import com.hamrosociety.dto.response.CreateInvoicesResponse;
import com.hamrosociety.dto.response.InvoiceResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.FeeFrequency;
import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.enums.InvoiceStatus;
import com.hamrosociety.enums.NotificationType;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.FeeMapper;
import com.hamrosociety.model.FeeInvoice;
import com.hamrosociety.model.FeeType;
import com.hamrosociety.model.Household;
import com.hamrosociety.repository.FeeInvoiceRepository;
import com.hamrosociety.repository.FeeTypeRepository;
import com.hamrosociety.repository.HouseholdRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.FeeInvoiceService;
import com.hamrosociety.service.Interface.NotificationService;
import com.hamrosociety.service.Interface.NotificationService.Message;
import com.hamrosociety.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FeeInvoiceServiceImpl implements FeeInvoiceService {

    private final FeeInvoiceRepository feeInvoiceRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final HouseholdRepository householdRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final NotificationService notificationService;
    private final FeeMapper feeMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> list(InvoiceStatus status, UUID householdId, UUID feeTypeId, int page, int size) {
        return PageResponse.of(feeInvoiceRepository
                .search(currentUser.societyId(), status, householdId, feeTypeId, PageUtil.of(page, size))
                .map(feeMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> myInvoices(int page, int size) {
        Pageable pageable = PageUtil.of(page, size);
        return PageResponse.of(societyMemberRepository.findHouseholdIdByMemberId(currentUser.memberId())
                .map(householdId -> feeInvoiceRepository
                        .search(currentUser.societyId(), null, householdId, null, pageable)
                        .map(feeMapper::toResponse))
                .orElseGet(() -> Page.empty(pageable)));
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse get(UUID invoiceId) {
        FeeInvoice invoice = feeInvoiceRepository.findByIdAndSocietyId(invoiceId, currentUser.societyId())
                .filter(i -> currentUser.isManager() || isMyHousehold(i.getHousehold().getId()))
                .orElseThrow(() -> ApiException.notFound("Invoice"));
        return feeMapper.toResponse(invoice);
    }

    /** The fee type is locked first, so two clicks cannot create the same invoices twice. */
    @Override
    @Transactional
    public CreateInvoicesResponse createForAllHouseholds(CreateInvoicesRequest request) {
        UUID societyId = currentUser.societyId();
        if (request.dueDate().isBefore(request.periodStart())) {
            throw ApiException.badRequest("Due date cannot be before the period start");
        }
        FeeType feeType = feeTypeRepository.findByIdAndSocietyIdForUpdate(request.feeTypeId(), societyId)
                .orElseThrow(() -> ApiException.notFound("Fee type"));
        if (!feeType.isActive()) {
            throw ApiException.conflict("This fee is not active");
        }

        LocalDate start = request.periodStart();
        LocalDate end = periodEnd(feeType.getFrequency(), start);
        Set<UUID> alreadyInvoiced = feeType.getFrequency() == FeeFrequency.ONE_TIME
                ? feeInvoiceRepository.findInvoicedHouseholdIds(feeType.getId())
                : feeInvoiceRepository.findInvoicedHouseholdIds(feeType.getId(), start, end);

        List<Household> households = householdRepository
                .findBySocietyIdAndStatusAndDeletedAtIsNull(societyId, HouseholdStatus.ACTIVE);
        int created = 0;
        for (Household household : households) {
            if (alreadyInvoiced.contains(household.getId())) {
                continue;
            }
            FeeInvoice invoice = new FeeInvoice();
            invoice.setSociety(household.getSociety());
            invoice.setHousehold(household);
            invoice.setFeeType(feeType);
            invoice.setPeriodStart(start);
            invoice.setPeriodEnd(end);
            invoice.setAmountDue(feeType.getAmount());
            invoice.setDueDate(request.dueDate());
            feeInvoiceRepository.save(invoice);
            created++;

            notificationService.notifyHousehold(household.getId(), new Message(NotificationType.PAYMENT,
                    "New invoice: " + feeType.getName(),
                    "Rs. " + feeType.getAmount() + " is due on " + request.dueDate(),
                    "INVOICE", invoice.getId()));
        }
        return new CreateInvoicesResponse(created, households.size() - created);
    }

    @Override
    @Transactional
    public int markOverdue() {
        return feeInvoiceRepository.markOverdue(LocalDate.now());
    }

    private LocalDate periodEnd(FeeFrequency frequency, LocalDate start) {
        return switch (frequency) {
            case MONTHLY -> start.plusMonths(1).minusDays(1);
            case QUARTERLY -> start.plusMonths(3).minusDays(1);
            case YEARLY -> start.plusYears(1).minusDays(1);
            case ONE_TIME -> start;
        };
    }

    private boolean isMyHousehold(UUID householdId) {
        return societyMemberRepository.findHouseholdIdByMemberId(currentUser.memberId())
                .filter(householdId::equals)
                .isPresent();
    }
}
