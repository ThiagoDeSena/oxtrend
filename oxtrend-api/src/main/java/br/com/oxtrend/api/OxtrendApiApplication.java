package br.com.oxtrend.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OxtrendApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(OxtrendApiApplication.class, args);
    }
}
