package eu.dodoslav.sctrading;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SctradingApplication {

    public static void main(String[] args) {
        SpringApplication.run(SctradingApplication.class, args);
    }
}
