package com.ebank.customerservice.mcp;

import com.ebank.customerservice.dto.CustomerRequestDTO;
import com.ebank.customerservice.dto.CustomerResponseDTO;
import com.ebank.customerservice.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifie que les methodes @Tool sont bien exposees comme outils MCP
 * et qu'elles delegent au service metier.
 */
@ExtendWith(MockitoExtension.class)
class CustomerMcpToolsTest {

    @Mock
    private CustomerService customerService;

    @Test
    void lesQuatreOutilsMcpSontEnregistres() {
        CustomerMcpTools tools = new CustomerMcpTools(customerService);
        ToolCallbackProvider provider = MethodToolCallbackProvider.builder().toolObjects(tools).build();

        ToolCallback[] callbacks = provider.getToolCallbacks();

        assertThat(callbacks).hasSize(4);
        assertThat(Arrays.stream(callbacks).map(c -> c.getToolDefinition().name()))
                .containsExactlyInAnyOrder("listCustomers", "getCustomerById", "searchCustomers", "createCustomer");
    }

    @Test
    void listCustomersDelegueAuService() {
        when(customerService.listCustomers()).thenReturn(List.of(
                CustomerResponseDTO.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build()));

        CustomerMcpTools tools = new CustomerMcpTools(customerService);

        assertThat(tools.listCustomers()).hasSize(1);
        verify(customerService).listCustomers();
    }

    @Test
    void createCustomerConstruitLaRequeteEtDelegueAuService() {
        when(customerService.createCustomer(any(CustomerRequestDTO.class))).thenReturn(
                CustomerResponseDTO.builder().id(3L).name("Alice").email("alice@ebank.com").build());

        CustomerMcpTools tools = new CustomerMcpTools(customerService);
        CustomerResponseDTO created = tools.createCustomer("Alice", "alice@ebank.com");

        assertThat(created.getId()).isEqualTo(3L);
        verify(customerService).createCustomer(any(CustomerRequestDTO.class));
    }
}
