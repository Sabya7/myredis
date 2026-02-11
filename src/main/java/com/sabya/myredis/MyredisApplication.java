package com.sabya.myredis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MyredisApplication {

	public static void main(String[] args) {
		SpringApplication.run(MyredisApplication.class, args);
	}

}
