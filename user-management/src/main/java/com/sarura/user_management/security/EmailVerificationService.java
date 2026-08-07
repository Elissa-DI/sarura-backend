package com.sarura.user_management.security;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {
    private final MailService mailService;

    public String generateVerificationCode() {
        return String.format("%06d", new Random().nextInt(999999));
    }

    public void sendVerificationCode(String email) {
        String code = generateVerificationCode();

//        mailService.sendEmail(email,"Verification Code","Please use the following code to complete your login: " + code);
    }

    public boolean verifyCode(String userEmail, String userEnteredCode, String sentCode ){
        return  sentCode.equals(userEnteredCode);
    }
}
