package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.HouseholdRequest;
import com.hamrosociety.dto.request.UpdateHouseholdRequest;
import com.hamrosociety.dto.response.HouseholdResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.HouseholdStatus;

import java.util.UUID;

public interface HouseholdService {

    PageResponse<HouseholdResponse> list(String search, HouseholdStatus status, int page, int size);

    HouseholdResponse get(UUID householdId);

    HouseholdResponse create(HouseholdRequest request);

    HouseholdResponse update(UUID householdId, UpdateHouseholdRequest request);

    void remove(UUID householdId);
}
