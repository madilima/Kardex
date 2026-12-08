package br.com.kardex;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class KardexApplication {

    public static void main(String[] args) {
        SpringApplication.run(KardexApplication.class, args);
    }
}
