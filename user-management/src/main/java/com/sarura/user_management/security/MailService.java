package com.sarura.user_management.security;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;


@Service
@RequiredArgsConstructor
public class MailService {

    private final SpringTemplateEngine templateEngine;

    private final JavaMailSender javaMailSender;

    public void initiatePasswordResetEmail(String toEmail, String fullName, String resetCode) {
        MimeMessage message = javaMailSender.createMimeMessage();
        try {
            MimeMessageHelper helper=new MimeMessageHelper(message,true);


            Context context= new Context();

            context.setVariable("fullName",fullName);
            context.setVariable("resetCode",resetCode.toCharArray());


            String htmlContent= templateEngine.process("initiate-password-reset",context);


            helper.setTo(toEmail);
            helper.setSubject("Password Reset Request");
            helper.setText(htmlContent,true);
            javaMailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email", e);
        }
    }

    public void sendVerificationEmail(String toEmail, String fullName, String code) {
        MimeMessage message = javaMailSender.createMimeMessage();
        try {
            MimeMessageHelper helper=new MimeMessageHelper(message,true);

            Context context= new Context();

            context.setVariable("fullName",fullName);
            context.setVariable("code",code);

            String htmlContent= templateEngine.process("verify-email",context);

            helper.setTo(toEmail);
            helper.setSubject("Verify your email");
            helper.setText(htmlContent,true);
            javaMailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email", e);
        }
    }

    public void sendPasswordResetSuccessEmail(String toEmail,String fullName){
        MimeMessage message = javaMailSender.createMimeMessage();
        try {
            MimeMessageHelper helper=new MimeMessageHelper(message,true);

            Context context= new Context();

            context.setVariable("fullName",fullName);

            String htmlContent= templateEngine.process("reset-password-success",context);

            helper.setTo(toEmail);
            helper.setSubject("Password Reset Success");
            helper.setText(htmlContent,true);
            javaMailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email", e);
        }
    }




}
