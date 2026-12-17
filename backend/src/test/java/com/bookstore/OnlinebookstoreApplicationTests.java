package com.bookstore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test that verifies the application context starts under the test
 * profile.
 */
@SpringBootTest
@ActiveProfiles("test")
class OnlinebookstoreApplicationTests {

	@Test
	void contextLoads() {
	}

}
