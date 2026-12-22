package es.uclm.Nester;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NesterApplication {

	public static void main(String[] args) {
		SpringApplication.run(NesterApplication.class, args);
	}

}
