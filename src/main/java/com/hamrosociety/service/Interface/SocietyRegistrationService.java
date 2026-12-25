package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.RegistrationCodeRequest;
import com.hamrosociety.dto.request.SocietyDetailsRequest;
import com.hamrosociety.dto.request.SocietyRegistrationRequest;
import com.hamrosociety.dto.response.CodeSentResponse;
import com.hamrosociety.dto.response.SocietyRequestResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface SocietyRegistrationService {

    CodeSentResponse sendCode(RegistrationCodeRequest request);

    /** For a new visitor: creates the User and the PENDING society. */
    SocietyRequestResponse register(SocietyRegistrationRequest request, MultipartFile pdf);

    /** For someone who already has an account and is logged in. */
    SocietyRequestResponse registerForCurrentUser(SocietyDetailsRequest request, MultipartFile pdf);

    List<SocietyRequestResponse> myRequests();
}
