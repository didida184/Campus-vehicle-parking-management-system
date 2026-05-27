package com.example.car_park;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Scanner;

@SpringBootApplication
@EnableScheduling  // 启用定时任务功能
// @MapperScan("com.example.car_park.repository")
public class CarParkApplication {

	public static void main(String[] args) {
		ApplicationContext context = SpringApplication.run(CarParkApplication.class, args);

	}
}
