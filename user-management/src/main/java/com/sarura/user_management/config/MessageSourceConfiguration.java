package com.sarura.user_management.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;

@Configuration
public class MessageSourceConfiguration {

    @Bean
    public ResourceBundleMessageSource messageSource (){

        ResourceBundleMessageSource messageSource= new ResourceBundleMessageSource();
        messageSource.setBasenames("i18n/messages");
       messageSource.setDefaultEncoding("UTF-8");
       messageSource.setUseCodeAsDefaultMessage(true);
       messageSource.setCacheSeconds(3600); // For Performance
        return  messageSource;


    }
}
