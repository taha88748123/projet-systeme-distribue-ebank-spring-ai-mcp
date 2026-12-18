package com.ebank.ebankservice.service;

import com.ebank.ebankservice.dto.BankAccountRequestDTO;
import com.ebank.ebankservice.dto.BankAccountResponseDTO;
import com.ebank.ebankservice.entities.BankAccount;
import com.ebank.ebankservice.exception.AccountNotFoundException;
import com.ebank.ebankservice.exception.CustomerNotFoundException;
import com.ebank.ebankservice.exception.CustomerServiceUnavailableException;
import com.ebank.ebankservice.feign.CustomerRestClient;
import com.ebank.ebankservice.model.Customer;
import com.ebank.ebankservice.repository.BankAccountRepository;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Logique metier des comptes bancaires.
 *
 * Les appels OpenFeign vers customer-service sont proteges par un Circuit Breaker
 * Resilience4j (instance "customerService") avec des methodes fallback :
 *  - lecture d'un compte : le client est remplace par un client "fallback" ;
 *  - creation / mise a jour : si le customer-service est indisponible, une erreur 503 est renvoyee ;
 *    si le client n'existe pas (404), une erreur 404 est renvoyee.
 */
@Service
@RequiredArgsConstructor
public class EBankService {

    public static final String FALLBACK_CUSTOMER_NAME = "Service client indisponible (fallback)";
    public static final String FALLBACK_CUSTOMER_EMAIL = "N/A";

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRestClient customerRestClient;

    @Transactional(readOnly = true)
    public List<BankAccountResponseDTO> listAccounts() {
        return bankAccountRepository.findAll()
                .stream()
                .map(BankAccountResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BankAccountResponseDTO> getAccountsByCustomer(Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId)
                .stream()
                .map(BankAccountResponseDTO::fromEntity)
                .toList();
    }

    /**
     * Retourne un compte enrichi avec son client (appel Feign protege par Resilience4j).
     * En cas d'indisponibilite du customer-service, le fallback retourne le compte
     * avec un client factice "Service client indisponible (fallback)".
     */
    @CircuitBreaker(name = "customerService", fallbackMethod = "fallbackCustomer")
    @Transactional(readOnly = true)
    public BankAccountResponseDTO getAccountById(Long id) {
        BankAccount account = findAccountOrThrow(id);
        Customer customer = customerRestClient.getCustomerById(account.getCustomerId());
        account.setCustomer(customer);
        return BankAccountResponseDTO.fromEntity(account);
    }

    /**
     * Fallback de getAccountById : conserve le 404 si le compte n'existe pas,
     * sinon renvoie le client de secours.
     */
    public BankAccountResponseDTO fallbackCustomer(Long id, Throwable ex) {
        if (ex instanceof AccountNotFoundException notFound) {
            throw notFound;
        }
        BankAccount account = findAccountOrThrow(id);
        account.setCustomer(Customer.builder()
                .id(account.getCustomerId())
                .name(FALLBACK_CUSTOMER_NAME)
                .email(FALLBACK_CUSTOMER_EMAIL)
                .build());
        return BankAccountResponseDTO.fromEntity(account);
    }

    /**
     * Cree un compte apres avoir verifie aupres de customer-service que le client existe.
     */
    @CircuitBreaker(name = "customerService", fallbackMethod = "fallbackCreateAccount")
    @Transactional
    public BankAccountResponseDTO createAccount(BankAccountRequestDTO request) {
        Customer customer = customerRestClient.getCustomerById(request.getCustomerId());
        if (customer == null || customer.getId() == null) {
            throw new CustomerNotFoundException(request.getCustomerId());
        }
        BankAccount account = BankAccount.builder()
                .balance(request.getBalance())
                .currency(request.getCurrency().trim())
                .type(request.getType())
                .customerId(customer.getId())
                .createdAt(LocalDate.now())
                .customer(customer)
                .build();
        return BankAccountResponseDTO.fromEntity(bankAccountRepository.save(account));
    }

    /**
     * Fallback de createAccount : 404 si le client n'existe pas, 503 si customer-service est indisponible.
     */
    public BankAccountResponseDTO fallbackCreateAccount(BankAccountRequestDTO request, Throwable ex) {
        throw translateCustomerFailure("creation", request.getCustomerId(), ex);
    }

    /**
     * Met a jour un compte existant (le client est revalide aupres de customer-service).
     */
    @CircuitBreaker(name = "customerService", fallbackMethod = "fallbackUpdateAccount")
    @Transactional
    public BankAccountResponseDTO updateAccount(Long id, BankAccountRequestDTO request) {
        BankAccount account = findAccountOrThrow(id);
        Customer customer = customerRestClient.getCustomerById(request.getCustomerId());
        if (customer == null || customer.getId() == null) {
            throw new CustomerNotFoundException(request.getCustomerId());
        }
        account.setBalance(request.getBalance());
        account.setCurrency(request.getCurrency().trim());
        account.setType(request.getType());
        account.setCustomerId(customer.getId());
        account.setCustomer(customer);
        return BankAccountResponseDTO.fromEntity(bankAccountRepository.save(account));
    }

    /**
     * Fallback de updateAccount.
     */
    public BankAccountResponseDTO fallbackUpdateAccount(Long id, BankAccountRequestDTO request, Throwable ex) {
        if (ex instanceof AccountNotFoundException notFound) {
            throw notFound;
        }
        throw translateCustomerFailure("mise a jour", request.getCustomerId(), ex);
    }

    @Transactional
    public void deleteAccount(Long id) {
        BankAccount account = findAccountOrThrow(id);
        bankAccountRepository.delete(account);
    }

    private BankAccount findAccountOrThrow(Long id) {
        return bankAccountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    /**
     * Traduit une erreur d'appel Feign en exception metier :
     *  - 404 cote customer-service -> CustomerNotFoundException (404)
     *  - autre erreur (service arrete, timeout, circuit ouvert) -> CustomerServiceUnavailableException (503)
     */
    private RuntimeException translateCustomerFailure(String operation, Long customerId, Throwable ex) {
        if (ex instanceof CustomerNotFoundException notFound) {
            return notFound;
        }
        if (ex instanceof FeignException.NotFound) {
            return new CustomerNotFoundException(customerId);
        }
        return new CustomerServiceUnavailableException(
                "Service client indisponible : impossible de verifier le client " + customerId
                        + " lors de la " + operation + " du compte (customer-service arrete ou circuit ouvert).",
                ex);
    }
}
