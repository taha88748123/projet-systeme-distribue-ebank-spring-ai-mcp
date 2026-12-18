package com.ebank.customerservice.service;

import com.ebank.customerservice.dto.CustomerRequestDTO;
import com.ebank.customerservice.dto.CustomerResponseDTO;
import com.ebank.customerservice.entities.Customer;
import com.ebank.customerservice.exception.CustomerNotFoundException;
import com.ebank.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires Mockito de la logique metier CustomerService.
 */
@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void listCustomersMapsEntitiesToDtos() {
        when(customerRepository.findAll()).thenReturn(List.of(
                Customer.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build(),
                Customer.builder().id(2L).name("Jane Smith").email("jane.smith@ebank.com").build()
        ));

        List<CustomerResponseDTO> result = customerService.listCustomers();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getName()).isEqualTo("John Doe");
    }

    @Test
    void getCustomerByIdReturnsDtoWhenFound() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(
                Customer.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build()));

        CustomerResponseDTO result = customerService.getCustomerById(1L);

        assertThat(result.getEmail()).isEqualTo("john.doe@ebank.com");
    }

    @Test
    void getCustomerByIdThrowsWhenNotFound() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomerById(99L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void createCustomerSavesTrimmedValues() {
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer c = invocation.getArgument(0);
            c.setId(10L);
            return c;
        });

        CustomerResponseDTO result = customerService.createCustomer(
                CustomerRequestDTO.builder().name("  Alice  ").email(" alice@ebank.com ").build());

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getName()).isEqualTo("Alice");
        assertThat(result.getEmail()).isEqualTo("alice@ebank.com");
    }

    @Test
    void updateCustomerUpdatesExistingEntity() {
        Customer existing = Customer.builder().id(1L).name("John").email("john@ebank.com").build();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponseDTO result = customerService.updateCustomer(1L,
                CustomerRequestDTO.builder().name("John Updated").email("john.updated@ebank.com").build());

        assertThat(result.getName()).isEqualTo("John Updated");
        assertThat(result.getEmail()).isEqualTo("john.updated@ebank.com");
    }

    @Test
    void updateCustomerThrowsWhenNotFound() {
        when(customerRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.updateCustomer(5L,
                CustomerRequestDTO.builder().name("X").email("x@ebank.com").build()))
                .isInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void deleteCustomerDeletesExistingEntity() {
        Customer existing = Customer.builder().id(1L).name("John").email("john@ebank.com").build();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));

        customerService.deleteCustomer(1L);

        verify(customerRepository).delete(existing);
    }

    @Test
    void deleteCustomerThrowsWhenNotFound() {
        when(customerRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.deleteCustomer(5L))
                .isInstanceOf(CustomerNotFoundException.class);
        verify(customerRepository, never()).delete(any());
    }

    @Test
    void searchCustomersUsesRepositoryWhenKeywordProvided() {
        when(customerRepository.findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase("john", "john"))
                .thenReturn(List.of(Customer.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build()));

        List<CustomerResponseDTO> result = customerService.searchCustomers(" john ");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("John Doe");
    }

    @Test
    void searchCustomersReturnsAllWhenKeywordBlank() {
        when(customerRepository.findAll()).thenReturn(List.of(
                Customer.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build()));

        List<CustomerResponseDTO> result = customerService.searchCustomers("  ");

        assertThat(result).hasSize(1);
        verify(customerRepository, never())
                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(any(), any());
    }
}
