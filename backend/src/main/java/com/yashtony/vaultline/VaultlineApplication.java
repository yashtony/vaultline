package com.yashtony.vaultline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Vaultline API — personal banking REST backend.
 *
 * Capstone project, K. J. Somaiya College of Engineering (Jan–May 2024).
 */
@SpringBootApplication
@EnableJpaAuditing
public class VaultlineApplication {

    public static void main(String[] args) {
        SpringApplication.run(VaultlineApplication.class, args);
    }
}
