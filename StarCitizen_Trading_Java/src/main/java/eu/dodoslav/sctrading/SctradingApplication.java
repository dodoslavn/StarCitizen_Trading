package eu.dodoslav.sctrading;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Packaged as a WAR for a standalone Tomcat 10.1. Extending
 * SpringBootServletInitializer is what lets the external container bootstrap
 * the application; the main method is kept so the app can still be run
 * directly during development.
 */
@SpringBootApplication
@EnableScheduling
public class SctradingApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(SctradingApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(SctradingApplication.class, args);
    }
}
