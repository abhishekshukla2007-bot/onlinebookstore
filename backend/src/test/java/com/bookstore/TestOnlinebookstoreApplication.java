package com.bookstore;

import org.springframework.boot.SpringApplication;

public class TestOnlinebookstoreApplication {

	public static void main(String[] args) {
		SpringApplication.from(OnlinebookstoreApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
