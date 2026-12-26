package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.FeeTypeResponse;
import com.hamrosociety.dto.response.InvoiceResponse;
import com.hamrosociety.dto.response.PaymentResponse;
import com.hamrosociety.model.FeeInvoice;
import com.hamrosociety.model.FeeType;
import com.hamrosociety.model.Payment;
import org.springframework.stereotype.Component;

@Component
public class FeeMapper {

    public FeeTypeResponse toResponse(FeeType feeType) {
        return new FeeTypeResponse(feeType.getId(), feeType.getName(), feeType.getDescription(),
                feeType.getAmount(), feeType.getFrequency(), feeType.isActive());
    }

    public InvoiceResponse toResponse(FeeInvoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getHousehold().getId(),
                invoice.getHousehold().getHouseholdNo(),
                invoice.getFeeType().getName(),
                invoice.getPeriodStart(),
                invoice.getPeriodEnd(),
                invoice.getAmountDue(),
                invoice.getAmountPaid(),
                invoice.getAmountDue().subtract(invoice.getAmountPaid()),
                invoice.getDueDate(),
                invoice.getStatus()
        );
    }

    public PaymentResponse toResponse(Payment payment) {
        FeeInvoice invoice = payment.getInvoice();
        return new PaymentResponse(
                payment.getId(),
                payment.getReceiptNo(),
                invoice == null ? null : invoice.getId(),
                payment.getHousehold().getId(),
                payment.getHousehold().getHouseholdNo(),
                invoice == null ? null : invoice.getFeeType().getName(),
                payment.getAmount(),
                payment.getMethod(),
                payment.getTransactionRef(),
                payment.getStatus(),
                payment.getPaidAt(),
                payment.getReceivedBy() == null ? null : payment.getReceivedBy().getFullName(),
                payment.getPaidBy() == null ? null : payment.getPaidBy().getId(),
                payment.getPaidBy() == null ? null : payment.getPaidBy().getFullName(),
                payment.getNote()
        );
    }
}
