package com.hamrosociety.service.Interface;

public interface EmailService {

    void sendPasswordCode(String to, String code, int validMinutes);

    void sendSocietyApproved(String to, String applicantName, String societyName);

    void sendSocietyRejected(String to, String applicantName, String societyName, String reason);
}
