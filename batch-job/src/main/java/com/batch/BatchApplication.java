package com.batch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import comon.dto.ApiResponse;

@SpringBootApplication
public class BatchApplication {
    public static void main(String[] args) {
    	ApiResponse aa;
        SpringApplication.run(BatchApplication.class, args);
    }
}