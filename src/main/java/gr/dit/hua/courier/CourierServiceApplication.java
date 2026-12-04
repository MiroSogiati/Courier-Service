package gr.dit.hua.courier;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Bootstraps the Courier Service Spring Boot application.
 */
@SpringBootApplication
public class CourierServiceApplication {

	/**
	 * Starts the Courier Service application.
	 *
	 * @param args command-line arguments passed to Spring Boot
	 */
	public static void main(String[] args) {
		SpringApplication.run(CourierServiceApplication.class, args);
	}

}
