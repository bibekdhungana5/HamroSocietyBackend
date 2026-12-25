package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.FeeTypeRequest;
import com.hamrosociety.dto.response.FeeTypeResponse;

import java.util.List;
import java.util.UUID;

public interface FeeTypeService {

    List<FeeTypeResponse> list();

    FeeTypeResponse create(FeeTypeRequest request);

    /** Invoices that already exist keep their old amount. */
    FeeTypeResponse update(UUID feeTypeId, FeeTypeRequest request);
}
