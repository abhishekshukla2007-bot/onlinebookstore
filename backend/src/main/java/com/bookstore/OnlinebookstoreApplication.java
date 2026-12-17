package com.bookstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the online bookstore Spring Boot application.
 */
@SpringBootApplication
public class OnlinebookstoreApplication {

	/**
	 * Creates the application entry-point configuration.
	 */
	public OnlinebookstoreApplication() {
	}

	/**
	 * Starts the bookstore application.
	 *
	 * @param args command-line arguments passed to Spring Boot
	 */
	public static void main(String[] args) {
		SpringApplication.run(OnlinebookstoreApplication.class, args);
	}

}
