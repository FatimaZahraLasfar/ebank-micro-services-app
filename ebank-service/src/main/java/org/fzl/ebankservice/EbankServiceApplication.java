
package org.fzl.ebankservice;

import org.fzl.ebankservice.entities.BankAccount;
import org.fzl.ebankservice.services.EbankService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    @ConditionalOnProperty(
            name = "app.seed.enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    CommandLineRunner commandLineRunner(EbankService ebankService) {
        return args -> {
            int maxAttempts = 10;

            for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                try {
                    seedAccounts(ebankService);
                    System.out.println("Successfully seeded 15 bank accounts.");
                    return;
                } catch (Exception e) {
                    System.err.println(
                            "Customer service unavailable. Attempt "
                                    + attempt + "/" + maxAttempts
                                    + ": " + e.getMessage()
                    );

                    if (attempt == maxAttempts) {
                        throw new IllegalStateException(
                                "Could not seed bank accounts: Customer service unavailable",
                                e
                        );
                    }

                    Thread.sleep(3000);
                }
            }
        };
    }

    private void seedAccounts(EbankService ebankService) {
        for (int customerId = 1; customerId <= 3; customerId++) {
            for (int j = 0; j < 5; j++) {
                ebankService.save(BankAccount.builder()
                        .type(Math.random() > 0.5
                                ? "CURRENT-ACCOUNT"
                                : "SAVING-ACCOUNT")
                        .balance(1000 + Math.random() * 60000)
                        .customerId((long) customerId)
                        .build());
            }
        }
    }
}
