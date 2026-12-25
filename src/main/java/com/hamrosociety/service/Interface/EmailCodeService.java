package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.response.CodeSentResponse;

public interface EmailCodeService {

    CodeSentResponse send(String email);

    /** Throws ApiException when the code is wrong, old or already used. */
    void verify(String email, String code);
}
