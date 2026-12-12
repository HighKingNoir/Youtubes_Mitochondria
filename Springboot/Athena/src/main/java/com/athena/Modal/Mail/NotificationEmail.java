package com.athena.Modal.Mail;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

@Builder
public record NotificationEmail(
        String subject,
        String recipient,
        String body,
        NotificationEmailEnum notificationEmailEnum
) {

}
