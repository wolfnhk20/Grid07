package com.wolf.jde;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@EnableScheduling
@SpringBootApplication
public class JdeApplication {

	public static void main(String[] args) {
		SpringApplication.run(JdeApplication.class, args);
	}

}
