package com.ebank.ebankservice.mcp;

import com.ebank.ebankservice.dto.BankAccountRequestDTO;
import com.ebank.ebankservice.dto.BankAccountResponseDTO;
import com.ebank.ebankservice.entities.AccountType;
import com.ebank.ebankservice.service.EBankService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifie les outils MCP du ebank-service : enregistrement des 5 outils,
 * creation de compte avec conversion du type et suppression.
 */
@ExtendWith(MockitoExtension.class)
class BankAccountMcpToolsTest {

    @Mock
    private EBankService eBankService;

    @Test
    void lesCinqOutilsMcpSontEnregistres() {
        BankAccountMcpTools tools = new BankAccountMcpTools(eBankService);
        ToolCallbackProvider provider = MethodToolCallbackProvider.builder().toolObjects(tools).build();

        ToolCallback[] callbacks = provider.getToolCallbacks();

        assertThat(callbacks).hasSize(5);
        assertThat(Arrays.stream(callbacks).map(c -> c.getToolDefinition().name()))
                .containsExactlyInAnyOrder("listAccounts", "getAccountById", "getAccountsByCustomer",
                        "createAccount", "deleteAccount");
    }

    @Test
    void createAccountConvertitLeTypeEtDelegueAuService() {
        when(eBankService.createAccount(any(BankAccountRequestDTO.class))).thenReturn(
                BankAccountResponseDTO.builder().id(7L).balance(1000.0).currency("EUR")
                        .type(AccountType.SAVINGS).customerId(1L).createdAt(LocalDate.now()).build());

        BankAccountMcpTools tools = new BankAccountMcpTools(eBankService);
        BankAccountResponseDTO result = tools.createAccount(1000.0, "EUR", "savings", 1L);

        ArgumentCaptor<BankAccountRequestDTO> captor = ArgumentCaptor.forClass(BankAccountRequestDTO.class);
        verify(eBankService).createAccount(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(AccountType.SAVINGS);
        assertThat(captor.getValue().getBalance()).isEqualTo(1000.0);
        assertThat(captor.getValue().getCustomerId()).isEqualTo(1L);
        assertThat(result.getId()).isEqualTo(7L);
    }

    @Test
    void createAccountRejetteUnTypeInvalide() {
        BankAccountMcpTools tools = new BankAccountMcpTools(eBankService);

        assertThatThrownBy(() -> tools.createAccount(1000.0, "EUR", "INCONNU", 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CURRENT")
                .hasMessageContaining("SAVINGS");
    }

    @Test
    void listAccountsEtDeleteAccountDeleguentAuService() {
        when(eBankService.listAccounts()).thenReturn(List.of(
                BankAccountResponseDTO.builder().id(1L).balance(15000.0).currency("EUR")
                        .type(AccountType.CURRENT).customerId(1L).build()));

        BankAccountMcpTools tools = new BankAccountMcpTools(eBankService);

        assertThat(tools.listAccounts()).hasSize(1);
        assertThat(tools.deleteAccount(1L)).contains("id=1");
        verify(eBankService).deleteAccount(1L);
    }
}
