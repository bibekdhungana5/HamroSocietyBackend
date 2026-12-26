package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.PaymentRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.PaymentResponse;
import com.hamrosociety.enums.InvoiceStatus;
import com.hamrosociety.enums.NotificationType;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.FeeMapper;
import com.hamrosociety.model.FeeInvoice;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.Payment;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.repository.FeeInvoiceRepository;
import com.hamrosociety.repository.HouseholdRepository;
import com.hamrosociety.repository.PaymentRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.NotificationService;
import com.hamrosociety.service.Interface.NotificationService.Message;
import com.hamrosociety.service.Interface.PaymentService;
import com.hamrosociety.service.Interface.TransactionService;
import com.hamrosociety.util.PageUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final FeeInvoiceRepository feeInvoiceRepository;
    private final HouseholdRepository householdRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final TransactionService transactionService;
    private final NotificationService notificationService;
    private final FeeMapper feeMapper;
    private final CurrentUser currentUser;
    private final SecureRandom random = new SecureRandom();

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> list(UUID householdId, int page, int size) {
        return PageResponse.of(paymentRepository
                .search(currentUser.societyId(), householdId, PageUtil.of(page, size))
                .map(feeMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> myPayments(int page, int size) {
        Pageable pageable = PageUtil.of(page, size);
        return PageResponse.of(societyMemberRepository.findHouseholdIdByMemberId(currentUser.memberId())
                .map(householdId -> paymentRepository.search(currentUser.societyId(), householdId, pageable)
                        .map(feeMapper::toResponse))
                .orElseGet(() -> Page.empty(pageable)));
    }

    /** Payment, invoice, fund and transaction are saved together, or nothing is saved. */
    @Override
    @Transactional
    public PaymentResponse record(PaymentRequest request) {
        UUID societyId = currentUser.societyId();
        FeeInvoice invoice = request.invoiceId() == null ? null : payInvoice(request, societyId);
        SocietyMember paidBy = request.memberId() == null ? null : societyMemberRepository
                .findByIdAndSocietyIdAndDeletedAtIsNull(request.memberId(), societyId)
                .orElseThrow(() -> ApiException.notFound("Member"));
        Household household = invoice != null ? invoice.getHousehold() : householdWithoutInvoice(request, paidBy, societyId);
        if (paidBy != null && (paidBy.getHousehold() == null
                || !paidBy.getHousehold().getId().equals(household.getId()))) {
            throw ApiException.badRequest("This member does not live in this household");
        }

        Payment payment = new Payment();
        payment.setSociety(household.getSociety());
        payment.setInvoice(invoice);
        payment.setHousehold(household);
        payment.setPaidBy(paidBy);
        payment.setNote(TextUtil.clean(request.note()));
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setTransactionRef(TextUtil.clean(request.transactionRef()));
        payment.setReceiptNo(newReceiptNo(societyId));
        payment.setPaidAt(LocalDateTime.now());
        payment.setReceivedBy(societyMemberRepository.getReferenceById(currentUser.memberId()));
        paymentRepository.save(payment);

        transactionService.recordPaymentIncome(payment, request.fundId());
        notificationService.notifyHousehold(household.getId(), new Message(NotificationType.PAYMENT,
                "Payment received", "Rs. " + request.amount() + ", receipt " + payment.getReceiptNo(),
                "PAYMENT", payment.getId()));
        return feeMapper.toResponse(payment);
    }

    private FeeInvoice payInvoice(PaymentRequest request, UUID societyId) {
        FeeInvoice invoice = feeInvoiceRepository.findByIdAndSocietyIdForUpdate(request.invoiceId(), societyId)
                .orElseThrow(() -> ApiException.notFound("Invoice"));
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getStatus() == InvoiceStatus.WAIVED) {
            throw ApiException.conflict("This invoice is already " + invoice.getStatus());
        }
        BigDecimal left = invoice.getAmountDue().subtract(invoice.getAmountPaid());
        if (request.amount().compareTo(left) > 0) {
            throw ApiException.conflict("The payment is more than what is left: " + left);
        }

        invoice.setAmountPaid(invoice.getAmountPaid().add(request.amount()));
        if (request.amount().compareTo(left) == 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else if (invoice.getStatus() != InvoiceStatus.OVERDUE) {
            invoice.setStatus(InvoiceStatus.PARTIAL);
        }
        return invoice;
    }

    private Household householdWithoutInvoice(PaymentRequest request, SocietyMember paidBy, UUID societyId) {
        if (TextUtil.clean(request.note()) == null) {
            throw ApiException.badRequest("Write what the payment is for");
        }
        if (request.householdId() != null) {
            return householdRepository.findByIdAndSocietyIdAndDeletedAtIsNull(request.householdId(), societyId)
                    .orElseThrow(() -> ApiException.notFound("Household"));
        }
        if (paidBy == null) {
            throw ApiException.badRequest("Choose who paid");
        }
        if (paidBy.getHousehold() == null) {
            throw ApiException.badRequest("Add this member to a household first");
        }
        return paidBy.getHousehold();
    }

    /** Example: R-20261225-9F3A61BC */
    private String newReceiptNo(UUID societyId) {
        String receiptNo;
        do {
            byte[] bytes = new byte[4];
            random.nextBytes(bytes);
            receiptNo = "R-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                    + "-" + HexFormat.of().withUpperCase().formatHex(bytes);
        } while (paymentRepository.existsBySocietyIdAndReceiptNo(societyId, receiptNo));
        return receiptNo;
    }
}
