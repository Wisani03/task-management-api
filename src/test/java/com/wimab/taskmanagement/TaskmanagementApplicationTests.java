
package com.wimab.taskmanagement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.mail.host=localhost",
		"spring.mail.port=1025",
		"spring.mail.username=test",
		"spring.mail.password=test",
		"app.mail.from=test@example.com",
		"app.jwt.secret=VGhpc0lzQVRlc3RTZWNyZXRLZXlGb3JUZXN0aW5n"
})
class TaskmanagementApplicationTests {

	@Test
	void contextLoads() {
	}
}
