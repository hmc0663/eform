package com.boc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import comon.dto.ApiResponse;

@SpringBootApplication
public class DockerApplication {
    public static void main(String[] args) {
    	ApiResponse aa;
        SpringApplication.run(DockerApplication.class, args);
    }
}