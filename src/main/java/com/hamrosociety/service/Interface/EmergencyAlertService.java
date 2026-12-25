package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.EmergencyAlertRequest;
import com.hamrosociety.dto.response.EmergencyAlertResponse;
import com.hamrosociety.dto.response.PageResponse;

import java.util.List;
import java.util.UUID;

public interface EmergencyAlertService {

    List<EmergencyAlertResponse> active();

    /** Active and resolved alerts. */
    PageResponse<EmergencyAlertResponse> history(int page, int size);

    EmergencyAlertResponse send(EmergencyAlertRequest request);

    EmergencyAlertResponse resolve(UUID alertId);
}
