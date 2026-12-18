package com.ebank.ebankservice.mcp;

import com.ebank.ebankservice.dto.BankAccountRequestDTO;
import com.ebank.ebankservice.dto.BankAccountResponseDTO;
import com.ebank.ebankservice.entities.AccountType;
import com.ebank.ebankservice.service.EBankService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Outils MCP (Model Context Protocol) exposes par le ebank-service.
 * Ils sont appeles par l'agent IA (ebank-bot) via le serveur MCP du microservice.
 */
@Component
@RequiredArgsConstructor
public class BankAccountMcpTools {

    private final EBankService eBankService;

    @Tool(name = "listAccounts", description = "Lister tous les comptes bancaires de la banque E-Bank")
    public List<BankAccountResponseDTO> listAccounts() {
        return eBankService.listAccounts();
    }

    @Tool(name = "getAccountById", description = "Recuperer un compte bancaire (et les informations de son client) a partir de son identifiant")
    public BankAccountResponseDTO getAccountById(
            @ToolParam(description = "Identifiant unique du compte bancaire") Long id) {
        return eBankService.getAccountById(id);
    }

    @Tool(name = "getAccountsByCustomer", description = "Lister tous les comptes bancaires appartenant a un client")
    public List<BankAccountResponseDTO> getAccountsByCustomer(
            @ToolParam(description = "Identifiant unique du client") Long customerId) {
        return eBankService.getAccountsByCustomer(customerId);
    }

    @Tool(name = "createAccount", description = "Creer un compte bancaire pour un client existant. Le type doit etre CURRENT (compte courant) ou SAVINGS (compte epargne)")
    public BankAccountResponseDTO createAccount(
            @ToolParam(description = "Solde initial du compte (superieur ou egal a 0)") double balance,
            @ToolParam(description = "Devise du compte, par exemple EUR") String currency,
            @ToolParam(description = "Type de compte : CURRENT ou SAVINGS") String type,
            @ToolParam(description = "Identifiant du client proprietaire (doit exister dans customer-service)") Long customerId) {
        AccountType accountType = parseAccountType(type);
        BankAccountRequestDTO request = BankAccountRequestDTO.builder()
                .balance(balance)
                .currency(currency)
                .type(accountType)
                .customerId(customerId)
                .build();
        return eBankService.createAccount(request);
    }

    @Tool(name = "deleteAccount", description = "Supprimer un compte bancaire a partir de son identifiant")
    public String deleteAccount(
            @ToolParam(description = "Identifiant unique du compte bancaire a supprimer") Long id) {
        eBankService.deleteAccount(id);
        return "Compte bancaire supprime avec succes : id=" + id;
    }

    /**
     * Convertit le type fourni par l'agent IA (chaine de caracteres) en enum AccountType.
     */
    private AccountType parseAccountType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Type de compte obligatoire. Valeurs acceptees : CURRENT, SAVINGS");
        }
        try {
            return AccountType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Type de compte invalide : " + type
                    + ". Valeurs acceptees : CURRENT, SAVINGS");
        }
    }
}
