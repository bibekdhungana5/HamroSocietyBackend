package com.hamrosociety.service.Interface;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    /** Throws ApiException when the file is missing, too big or not a real PDF. */
    void checkPdf(MultipartFile file);

    /** Saves the PDF under a random name and returns that name. */
    String savePdf(MultipartFile file);

    Resource load(String fileName);
}
