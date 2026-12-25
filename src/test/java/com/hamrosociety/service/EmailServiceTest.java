package com.hamrosociety.service;

import com.hamrosociety.exception.ApiException;
import com.hamrosociety.service.Impl.EmailServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class EmailServiceTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);

    @Test
    void sendsPasswordCode() {
        service(true).sendPasswordCode("ram@test.com", "123456", 10);
        assertThat(sentMessage().getText()).contains("123456", "10 minutes");
    }

    @Test
    void sendsApprovedEmail() {
        service(true).sendSocietyApproved("ram@test.com", "Ram", "Society A");
        SimpleMailMessage message = sentMessage();
        assertThat(message.getFrom()).isEqualTo("from@test.com");
        assertThat(message.getTo()).containsExactly("ram@test.com");
        assertThat(message.getText()).contains("Ram", "Society A", "is approved");
    }

    @Test
    void sendsRejectedEmailWithReason() {
        service(true).sendSocietyRejected("ram@test.com", "Ram", "Society A", "Document missing");
        assertThat(sentMessage().getText()).contains("Society A", "not approved", "Document missing");
    }

    @Test
    void sendsNothingWhenMailIsOff() {
        service(false).sendSocietyApproved("ram@test.com", "Ram", "Society A");
        verifyNoInteractions(mailSender);
    }

    @Test
    void failedEmailGivesAClearError() {
        doThrow(new MailSendException("down")).when(mailSender).send(any(SimpleMailMessage.class));
        assertThatThrownBy(() -> service(true).sendPasswordCode("ram@test.com", "123456", 10))
                .isInstanceOf(ApiException.class);
    }

    private EmailServiceImpl service(boolean enabled) {
        EmailServiceImpl service = new EmailServiceImpl(mailSender);
        ReflectionTestUtils.setField(service, "from", "from@test.com");
        ReflectionTestUtils.setField(service, "enabled", enabled);
        return service;
    }

    private SimpleMailMessage sentMessage() {
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        return message.getValue();
    }
}
