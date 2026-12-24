package com.example.quanlydancu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class QuanLyDanCuApplication {

	public static void main(String[] args) {
		SpringApplication.run(QuanLyDanCuApplication.class, args);
	}

}
