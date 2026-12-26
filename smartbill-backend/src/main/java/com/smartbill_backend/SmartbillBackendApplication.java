package com.smartbill_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartbillBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(SmartbillBackendApplication.class, args);
	}

}
