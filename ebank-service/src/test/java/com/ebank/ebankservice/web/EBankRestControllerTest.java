package com.ebank.ebankservice.web;

import com.ebank.ebankservice.dto.BankAccountRequestDTO;
import com.ebank.ebankservice.dto.BankAccountResponseDTO;
import com.ebank.ebankservice.entities.AccountType;
import com.ebank.ebankservice.exception.AccountNotFoundException;
import com.ebank.ebankservice.exception.CustomerNotFoundException;
import com.ebank.ebankservice.exception.CustomerServiceUnavailableException;
import com.ebank.ebankservice.model.Customer;
import com.ebank.ebankservice.service.EBankService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test slice MVC du controleur ebank-service avec le service mocke.
 */
@WebMvcTest(controllers = EBankRestController.class)
class EBankRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EBankService eBankService;

    private BankAccountResponseDTO accountWithCustomer() {
        return BankAccountResponseDTO.builder()
                .id(1L).balance(15000.0).currency("EUR").type(AccountType.CURRENT)
                .createdAt(LocalDate.of(2026, 1, 15)).customerId(1L)
                .customer(Customer.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build())
                .build();
    }

    @Test
    void listAccountsReturnsJsonArray() throws Exception {
        when(eBankService.listAccounts()).thenReturn(List.of(accountWithCustomer()));

        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].currency").value("EUR"))
                .andExpect(jsonPath("$[0].type").value("CURRENT"));
    }

    @Test
    void getAccountByIdReturnsAccountEnrichedWithCustomer() throws Exception {
        when(eBankService.getAccountById(1L)).thenReturn(accountWithCustomer());

        mockMvc.perform(get("/api/accounts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customer.name").value("John Doe"));
    }

    @Test
    void getAccountByIdReturnsFallbackCustomerWhenCustomerServiceIsDown() throws Exception {
        BankAccountResponseDTO fallback = accountWithCustomer();
        fallback.setCustomer(Customer.builder().id(1L)
                .name("Service client indisponible (fallback)").email("N/A").build());
        when(eBankService.getAccountById(1L)).thenReturn(fallback);

        mockMvc.perform(get("/api/accounts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Service client indisponible (fallback)"))
                .andExpect(jsonPath("$.customer.email").value("N/A"));
    }

    @Test
    void getAccountByIdReturns404WhenNotFound() throws Exception {
        when(eBankService.getAccountById(99L)).thenThrow(new AccountNotFoundException(99L));

        mockMvc.perform(get("/api/accounts/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getAccountsByCustomerReturnsAccounts() throws Exception {
        when(eBankService.getAccountsByCustomer(1L)).thenReturn(List.of(accountWithCustomer()));

        mockMvc.perform(get("/api/accounts/by-customer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].customerId").value(1));
    }

    @Test
    void createAccountReturns201() throws Exception {
        BankAccountRequestDTO request = BankAccountRequestDTO.builder()
                .balance(15000.0).currency("EUR").type(AccountType.CURRENT).customerId(1L).build();
        when(eBankService.createAccount(any(BankAccountRequestDTO.class))).thenReturn(accountWithCustomer());

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customer.name").value("John Doe"));
    }

    @Test
    void createAccountReturns400WhenInvalid() throws Exception {
        BankAccountRequestDTO request = BankAccountRequestDTO.builder()
                .balance(-10.0).currency(" ").customerId(null).build();

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.balance").exists())
                .andExpect(jsonPath("$.fieldErrors.currency").exists())
                .andExpect(jsonPath("$.fieldErrors.type").exists())
                .andExpect(jsonPath("$.fieldErrors.customerId").exists());
    }

    @Test
    void createAccountReturns404WhenCustomerDoesNotExist() throws Exception {
        BankAccountRequestDTO request = BankAccountRequestDTO.builder()
                .balance(15000.0).currency("EUR").type(AccountType.CURRENT).customerId(99L).build();
        when(eBankService.createAccount(any(BankAccountRequestDTO.class)))
                .thenThrow(new CustomerNotFoundException(99L));

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Client introuvable dans customer-service avec l'identifiant : 99"));
    }

    @Test
    void createAccountReturns503WhenCustomerServiceIsUnavailable() throws Exception {
        BankAccountRequestDTO request = BankAccountRequestDTO.builder()
                .balance(15000.0).currency("EUR").type(AccountType.CURRENT).customerId(1L).build();
        when(eBankService.createAccount(any(BankAccountRequestDTO.class)))
                .thenThrow(new CustomerServiceUnavailableException("Service client indisponible"));

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Service client indisponible"));
    }

    @Test
    void updateAccountReturnsUpdatedAccount() throws Exception {
        BankAccountRequestDTO request = BankAccountRequestDTO.builder()
                .balance(20000.0).currency("EUR").type(AccountType.SAVINGS).customerId(1L).build();
        BankAccountResponseDTO updated = accountWithCustomer();
        updated.setBalance(20000.0);
        updated.setType(AccountType.SAVINGS);
        when(eBankService.updateAccount(eq(1L), any(BankAccountRequestDTO.class))).thenReturn(updated);

        mockMvc.perform(put("/api/accounts/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(20000.0))
                .andExpect(jsonPath("$.type").value("SAVINGS"));
    }

    @Test
    void deleteAccountReturns204() throws Exception {
        doNothing().when(eBankService).deleteAccount(1L);

        mockMvc.perform(delete("/api/accounts/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteAccountReturns404WhenNotFound() throws Exception {
        doThrow(new AccountNotFoundException(42L)).when(eBankService).deleteAccount(42L);

        mockMvc.perform(delete("/api/accounts/42"))
                .andExpect(status().isNotFound());
    }
}
