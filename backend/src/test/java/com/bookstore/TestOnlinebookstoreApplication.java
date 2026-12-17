package com.bookstore;

import org.springframework.boot.SpringApplication;

/**
 * Test entry point that starts the application with Testcontainers support.
 */
public class TestOnlinebookstoreApplication {

	/**
	 * Starts the application using the test container configuration.
	 *
	 * @param args command-line arguments passed to Spring Boot
	 */
	public static void main(String[] args) {
		SpringApplication.from(OnlinebookstoreApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
