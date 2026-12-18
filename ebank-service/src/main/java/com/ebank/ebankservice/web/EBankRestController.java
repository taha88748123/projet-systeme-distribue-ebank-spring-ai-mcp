package com.ebank.ebankservice.web;

import com.ebank.ebankservice.dto.BankAccountRequestDTO;
import com.ebank.ebankservice.dto.BankAccountResponseDTO;
import com.ebank.ebankservice.service.EBankService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST des comptes bancaires (port 8082, et via la gateway sur /api/accounts).
 */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "Gestion des comptes bancaires E-Bank")
public class EBankRestController {

    private final EBankService eBankService;

    @GetMapping
    @Operation(summary = "Lister tous les comptes bancaires")
    public List<BankAccountResponseDTO> listAccounts() {
        return eBankService.listAccounts();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Recuperer un compte par son identifiant (avec le client enrichi via Feign)")
    public BankAccountResponseDTO getAccountById(@PathVariable Long id) {
        return eBankService.getAccountById(id);
    }

    @GetMapping("/by-customer/{customerId}")
    @Operation(summary = "Lister les comptes d'un client")
    public List<BankAccountResponseDTO> getAccountsByCustomer(@PathVariable Long customerId) {
        return eBankService.getAccountsByCustomer(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un compte bancaire apres verification du client via Feign")
    public BankAccountResponseDTO createAccount(@Valid @RequestBody BankAccountRequestDTO request) {
        return eBankService.createAccount(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour un compte bancaire existant")
    public BankAccountResponseDTO updateAccount(@PathVariable Long id,
                                                @Valid @RequestBody BankAccountRequestDTO request) {
        return eBankService.updateAccount(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un compte bancaire")
    public void deleteAccount(@PathVariable Long id) {
        eBankService.deleteAccount(id);
    }
}
