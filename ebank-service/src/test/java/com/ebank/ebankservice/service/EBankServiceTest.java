package com.ebank.ebankservice.service;

import com.ebank.ebankservice.dto.BankAccountRequestDTO;
import com.ebank.ebankservice.dto.BankAccountResponseDTO;
import com.ebank.ebankservice.entities.AccountType;
import com.ebank.ebankservice.entities.BankAccount;
import com.ebank.ebankservice.exception.AccountNotFoundException;
import com.ebank.ebankservice.exception.CustomerNotFoundException;
import com.ebank.ebankservice.exception.CustomerServiceUnavailableException;
import com.ebank.ebankservice.feign.CustomerRestClient;
import com.ebank.ebankservice.model.Customer;
import com.ebank.ebankservice.repository.BankAccountRepository;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires Mockito du service EBankService :
 *  - fonctionnement nominal avec Feign mocke,
 *  - comportement des fallbacks Resilience4j (service client indisponible, client inexistant).
 */
@ExtendWith(MockitoExtension.class)
class EBankServiceTest {

    @Mock
    private BankAccountRepository bankAccountRepository;

    @Mock
    private CustomerRestClient customerRestClient;

    @InjectMocks
    private EBankService eBankService;

    private BankAccount buildAccount(Long id) {
        return BankAccount.builder()
                .id(id)
                .balance(15000.0)
                .currency("EUR")
                .type(AccountType.CURRENT)
                .createdAt(LocalDate.of(2026, 1, 15))
                .customerId(1L)
                .build();
    }

    private BankAccountRequestDTO buildRequest(Long customerId) {
        return BankAccountRequestDTO.builder()
                .balance(5000.0)
                .currency("EUR")
                .type(AccountType.SAVINGS)
                .customerId(customerId)
                .build();
    }

    private FeignException notFoundFromCustomerService() {
        Request request = Request.create(Request.HttpMethod.GET, "/api/customers/99",
                Map.of(), null, StandardCharsets.UTF_8, null);
        Response response = Response.builder()
                .status(404)
                .reason("Not Found")
                .request(request)
                .headers(new HashMap<>())
                .build();
        return FeignException.errorStatus("CustomerRestClient#getCustomerById(Long)", response);
    }

    @Test
    void listAccountsReturnsAllAccounts() {
        when(bankAccountRepository.findAll()).thenReturn(List.of(buildAccount(1L), buildAccount(2L)));

        List<BankAccountResponseDTO> result = eBankService.listAccounts();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getCurrency()).isEqualTo("EUR");
    }

    @Test
    void getAccountsByCustomerFiltersByCustomerId() {
        when(bankAccountRepository.findByCustomerId(1L)).thenReturn(List.of(buildAccount(1L)));

        List<BankAccountResponseDTO> result = eBankService.getAccountsByCustomer(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCustomerId()).isEqualTo(1L);
    }

    @Test
    void getAccountByIdEnrichesAccountWithCustomerFromFeign() {
        BankAccount account = buildAccount(1L);
        when(bankAccountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(customerRestClient.getCustomerById(1L)).thenReturn(
                Customer.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build());

        BankAccountResponseDTO result = eBankService.getAccountById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCustomer()).isNotNull();
        assertThat(result.getCustomer().getName()).isEqualTo("John Doe");
        assertThat(result.getCustomer().getEmail()).isEqualTo("john.doe@ebank.com");
    }

    @Test
    void getAccountByIdThrowsWhenAccountDoesNotExist() {
        when(bankAccountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eBankService.getAccountById(99L))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void fallbackCustomerReturnsAccountWithFallbackCustomerWhenCustomerServiceFails() {
        BankAccount account = buildAccount(1L);
        when(bankAccountRepository.findById(1L)).thenReturn(Optional.of(account));

        BankAccountResponseDTO result = eBankService.fallbackCustomer(1L, new RuntimeException("Connection refused"));

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCustomer()).isNotNull();
        assertThat(result.getCustomer().getId()).isEqualTo(1L);
        assertThat(result.getCustomer().getName()).isEqualTo("Service client indisponible (fallback)");
        assertThat(result.getCustomer().getEmail()).isEqualTo("N/A");
    }

    @Test
    void fallbackCustomerRethrowsAccountNotFound() {
        assertThatThrownBy(() -> eBankService.fallbackCustomer(99L, new AccountNotFoundException(99L)))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void createAccountSavesAccountWhenCustomerExists() {
        when(customerRestClient.getCustomerById(1L)).thenReturn(
                Customer.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build());
        when(bankAccountRepository.save(any(BankAccount.class))).thenAnswer(invocation -> {
            BankAccount a = invocation.getArgument(0);
            a.setId(10L);
            return a;
        });

        BankAccountResponseDTO result = eBankService.createAccount(buildRequest(1L));

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getBalance()).isEqualTo(5000.0);
        assertThat(result.getType()).isEqualTo(AccountType.SAVINGS);
        assertThat(result.getCreatedAt()).isEqualTo(LocalDate.now());
        assertThat(result.getCustomer()).isNotNull();
        assertThat(result.getCustomer().getId()).isEqualTo(1L);
    }

    @Test
    void fallbackCreateAccountThrowsCustomerNotFoundWhenFeignReturns404() {
        BankAccountRequestDTO request = buildRequest(99L);

        assertThatThrownBy(() -> eBankService.fallbackCreateAccount(request, notFoundFromCustomerService()))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void fallbackCreateAccountThrowsServiceUnavailableWhenCustomerServiceIsDown() {
        BankAccountRequestDTO request = buildRequest(1L);

        assertThatThrownBy(() -> eBankService.fallbackCreateAccount(request, new RuntimeException("Connection refused")))
                .isInstanceOf(CustomerServiceUnavailableException.class)
                .hasMessageContaining("indisponible");
    }

    @Test
    void updateAccountUpdatesExistingAccount() {
        BankAccount existing = buildAccount(1L);
        when(bankAccountRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerRestClient.getCustomerById(2L)).thenReturn(
                Customer.builder().id(2L).name("Jane Smith").email("jane.smith@ebank.com").build());
        when(bankAccountRepository.save(any(BankAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BankAccountResponseDTO result = eBankService.updateAccount(1L, buildRequest(2L));

        assertThat(result.getBalance()).isEqualTo(5000.0);
        assertThat(result.getType()).isEqualTo(AccountType.SAVINGS);
        assertThat(result.getCustomerId()).isEqualTo(2L);
        assertThat(result.getCustomer().getName()).isEqualTo("Jane Smith");
    }

    @Test
    void fallbackUpdateAccountRethrowsAccountNotFound() {
        assertThatThrownBy(() -> eBankService.fallbackUpdateAccount(99L, buildRequest(1L), new AccountNotFoundException(99L)))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void fallbackUpdateAccountThrowsServiceUnavailableWhenCustomerServiceIsDown() {
        assertThatThrownBy(() -> eBankService.fallbackUpdateAccount(1L, buildRequest(1L),
                new RuntimeException("Read timed out")))
                .isInstanceOf(CustomerServiceUnavailableException.class);
    }

    @Test
    void deleteAccountDeletesExistingAccount() {
        BankAccount existing = buildAccount(1L);
        when(bankAccountRepository.findById(1L)).thenReturn(Optional.of(existing));

        eBankService.deleteAccount(1L);

        verify(bankAccountRepository).delete(existing);
    }

    @Test
    void deleteAccountThrowsWhenNotFound() {
        when(bankAccountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eBankService.deleteAccount(99L))
                .isInstanceOf(AccountNotFoundException.class);
    }
}
