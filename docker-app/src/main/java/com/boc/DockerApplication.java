package com.boc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import comon.dto.ApiResponse;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class DockerApplication {
    public static void main(String[] args) {
 
        SpringApplication.run(DockerApplication.class, args);
    }
}