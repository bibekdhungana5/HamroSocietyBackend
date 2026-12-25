package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.AssignComplaintRequest;
import com.hamrosociety.dto.request.ComplaintRequest;
import com.hamrosociety.dto.request.ComplaintStatusRequest;
import com.hamrosociety.dto.response.ComplaintResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.ComplaintStatus;

import java.util.UUID;

public interface ComplaintService {

    ComplaintResponse submit(ComplaintRequest request);

    PageResponse<ComplaintResponse> myComplaints(int page, int size);

    PageResponse<ComplaintResponse> listAll(ComplaintStatus status, int page, int size);

    /** Residents can open only their own complaints. */
    ComplaintResponse get(UUID complaintId);

    ComplaintResponse assign(UUID complaintId, AssignComplaintRequest request);

    ComplaintResponse changeStatus(UUID complaintId, ComplaintStatusRequest request);
}
