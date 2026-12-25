package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.PaymentRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.PaymentResponse;

import java.util.UUID;

public interface PaymentService {

    PageResponse<PaymentResponse> list(UUID householdId, int page, int size);

    PageResponse<PaymentResponse> myPayments(int page, int size);

    PaymentResponse record(PaymentRequest request);
}
