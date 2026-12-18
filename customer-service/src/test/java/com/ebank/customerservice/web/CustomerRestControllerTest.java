package com.ebank.customerservice.web;

import com.ebank.customerservice.dto.CustomerRequestDTO;
import com.ebank.customerservice.dto.CustomerResponseDTO;
import com.ebank.customerservice.exception.CustomerNotFoundException;
import com.ebank.customerservice.service.CustomerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
 * Test de la couche web (slice MVC) avec le service mocke.
 */
@WebMvcTest(controllers = CustomerRestController.class)
class CustomerRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void listCustomersReturnsJsonArray() throws Exception {
        when(customerService.listCustomers()).thenReturn(List.of(
                CustomerResponseDTO.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build(),
                CustomerResponseDTO.builder().id(2L).name("Jane Smith").email("jane.smith@ebank.com").build()
        ));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("John Doe"))
                .andExpect(jsonPath("$[0].email").value("john.doe@ebank.com"));
    }

    @Test
    void getCustomerByIdReturnsCustomer() throws Exception {
        when(customerService.getCustomerById(1L)).thenReturn(
                CustomerResponseDTO.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build());

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("John Doe"));
    }

    @Test
    void getCustomerByIdReturns404WhenNotFound() throws Exception {
        when(customerService.getCustomerById(99L)).thenThrow(new CustomerNotFoundException(99L));

        mockMvc.perform(get("/api/customers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Client introuvable avec l'identifiant : 99"));
    }

    @Test
    void createCustomerReturns201() throws Exception {
        CustomerRequestDTO request = CustomerRequestDTO.builder()
                .name("Alice Martin").email("alice.martin@ebank.com").build();
        when(customerService.createCustomer(any(CustomerRequestDTO.class))).thenReturn(
                CustomerResponseDTO.builder().id(10L).name("Alice Martin").email("alice.martin@ebank.com").build());

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Alice Martin"));
    }

    @Test
    void createCustomerReturns400WhenInvalid() throws Exception {
        CustomerRequestDTO request = CustomerRequestDTO.builder()
                .name(" ").email("email-invalide").build();

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void updateCustomerReturnsUpdatedCustomer() throws Exception {
        CustomerRequestDTO request = CustomerRequestDTO.builder()
                .name("John Updated").email("john.updated@ebank.com").build();
        when(customerService.updateCustomer(eq(1L), any(CustomerRequestDTO.class))).thenReturn(
                CustomerResponseDTO.builder().id(1L).name("John Updated").email("john.updated@ebank.com").build());

        mockMvc.perform(put("/api/customers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("John Updated"));
    }

    @Test
    void deleteCustomerReturns204() throws Exception {
        doNothing().when(customerService).deleteCustomer(1L);

        mockMvc.perform(delete("/api/customers/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteCustomerReturns404WhenNotFound() throws Exception {
        doThrow(new CustomerNotFoundException(42L)).when(customerService).deleteCustomer(42L);

        mockMvc.perform(delete("/api/customers/42"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchCustomersReturnsMatchingCustomers() throws Exception {
        when(customerService.searchCustomers("john")).thenReturn(List.of(
                CustomerResponseDTO.builder().id(1L).name("John Doe").email("john.doe@ebank.com").build()));

        mockMvc.perform(get("/api/customers/search").param("keyword", "john"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("John Doe"));
    }
}
