package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.FundRequest;
import com.hamrosociety.dto.request.UpdateFundRequest;
import com.hamrosociety.dto.response.FundResponse;
import com.hamrosociety.dto.response.FundSummaryResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface FundService {

    List<FundResponse> list();

    /** Income and expense between two dates. Empty dates mean no limit. */
    FundSummaryResponse summary(LocalDate from, LocalDate to);

    FundResponse create(FundRequest request);

    FundResponse update(UUID fundId, UpdateFundRequest request);
}
