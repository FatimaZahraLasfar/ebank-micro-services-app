
package org.fzl.ebankservice.services;

import org.fzl.ebankservice.entities.BankAccount;
import org.fzl.ebankservice.feign.CustomerRestClient;
import org.fzl.ebankservice.model.Customer;
import org.fzl.ebankservice.repository.BankAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class EbankService {

    private final CustomerRestClient customerRestClient;
    private final BankAccountRepository accountRepository;

    @Value("${app.internal.token}")
    private String internalToken;

    public EbankService(
            BankAccountRepository accountRepository,
            CustomerRestClient customerRestClient) {
        this.accountRepository = accountRepository;
        this.customerRestClient = customerRestClient;
    }

    public List<BankAccount> getAllBankAccounts() {
        return accountRepository.findAll();
    }

    public List<BankAccount> getBankAccountsByCustomerId(Long customerId) {
        return accountRepository.findByCustomerId(customerId);
    }

    public BankAccount getBankAccountById(String id) {
        BankAccount bankAccount = accountRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Account not found"));

        Customer customer = customerRestClient.getCustomerById(
                bankAccount.getCustomerId(),
                internalToken
        );

        bankAccount.setCustomer(customer);
        return bankAccount;
    }

    public BankAccount save(BankAccount bankAccount) {

        if (bankAccount.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Invalid customer ID");
        }

        if (bankAccount.getBalance() < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }

        // Fail closed: customer must exist and Customer service must respond.
        customerRestClient.getCustomerById(
                bankAccount.getCustomerId(),
                internalToken
        );

        bankAccount.setId(UUID.randomUUID().toString());
        bankAccount.setCreatedAt(new Date());

        return accountRepository.save(bankAccount);
    }
}
