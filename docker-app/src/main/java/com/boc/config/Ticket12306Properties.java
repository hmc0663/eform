package com.boc.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import javax.validation.constraints.NotBlank;

@Data
@Component
@ConfigurationProperties(prefix = "ticket.12306")
@Validated
public class Ticket12306Properties {
    
    @NotBlank
    private String baseUrl = "https://kyfw.12306.cn";
    
    private String loginUrl = "/passport/web/login";
    
    private String captchaUrl = "/passport/captcha/captcha-image";
    
    private String checkCaptchaUrl = "/passport/captcha/captcha-check";
    
    private String queryUrl = "/otn/leftTicket/query";
    
    private String submitOrderUrl = "/otn/leftTicket/submitOrderRequest";
    
    // 抢票配置
    private int maxRetryCount = 1000;
    
    private int threadPoolSize = 5;
    
    private long retryInterval = 1000;
    
    private long maxRetryInterval = 5000;
}