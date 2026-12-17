package com.zik00.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {"com.zik00.shop", "com.zik00.admin"})
@EntityScan(basePackages = {"com.zik00.shop", "com.zik00.admin"})
@EnableJpaRepositories(basePackages = {"com.zik00.shop", "com.zik00.admin"})
@EnableScheduling
public class ShopApplication {

    public static void main(String[] args) {
        // A running devtools process can remain alive after a failed classpath reload,
        // leaving the reverse proxy with no HTTP listener. Backend restarts are manual.
        System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(ShopApplication.class, args);
    }

}
