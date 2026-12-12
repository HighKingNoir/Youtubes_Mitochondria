package com.athena.Services;


import com.athena.Modal.Mail.NotificationEmail;
import com.athena.Modal.Mail.NotificationEmailEnum;
import com.athena.Exception.SivantisException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

@AllArgsConstructor
@Slf4j
@Service
public class MailService {
    private SpringTemplateEngine templateEngine;
    private final ObjectProvider<JavaMailSender> javaMailSenderProvider;

    @Async
    public void sendEmail(NotificationEmail notificationEmail) {
        JavaMailSender javaMailSender = javaMailSenderProvider.getIfAvailable();
        if (javaMailSender == null) {
            log.warn("Mail is not configured (spring.mail.username/password) in application-dev.properties; not sending {} email to {}",
                    notificationEmail.notificationEmailEnum(), notificationEmail.recipient());
            return;
        }
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "UTF-8");

        // Set the dynamic link as a Thymeleaf context variable
        Context context = new Context();
        if(notificationEmail.notificationEmailEnum().equals(NotificationEmailEnum.ChangeEmail)){
            context.setVariable("verificationCode", notificationEmail.body());
        }
        else {
            context.setVariable("buttonLink", notificationEmail.body());
        }


        String emailContent = null;
        switch (notificationEmail.notificationEmailEnum()){
            case Activation -> emailContent = templateEngine.process("ActivationTemplate", context);
            case ForgotPassword -> emailContent = templateEngine.process("ForgotPasswordTemplate", context);
            case ChangeEmail -> emailContent = templateEngine.process("ChangeEmailTemplate",  context);
        }

        try {
            helper.setTo(notificationEmail.recipient());
            helper.setSubject(notificationEmail.subject());
            helper.setText(emailContent, true);
            javaMailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new SivantisException("Email Failed To Send");
        }
    }
}
