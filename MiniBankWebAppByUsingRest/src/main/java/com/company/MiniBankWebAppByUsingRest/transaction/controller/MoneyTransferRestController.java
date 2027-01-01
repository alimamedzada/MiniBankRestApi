package com.company.MiniBankWebAppByUsingRest.transaction.controller;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.service.inter.IdempotencyResult;
import com.company.MiniBankByUsingSpring.transaction.service.inter.IdempotencyServiceInter;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.account.dto.AccountsDTO;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.MoneyTransferResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.QuickTransferDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
public class MoneyTransferRestController {

    private static final String IDEMPOTENCY_REPLAYED_HEADER = "Idempotency-Replayed";
    private static final String TRANSFER_SUCCESS_MESSAGE = "The transfer process has been successfully completed.";

    private final AccountServiceInter aService;
    private final CustomerServiceInter cService;
    private final CustomersMapper cMapper;
    private final TransactionServiceInter tService;
    private final TransactionMapper tMapper;
    private final IdempotencyServiceInter idempotencyService;

    public MoneyTransferRestController(AccountServiceInter aService,
                                       CustomerServiceInter cService,
                                       TransactionMapper tMapper,
                                       CustomersMapper cMapper,
                                       TransactionServiceInter tService,
                                       IdempotencyServiceInter idempotencyService) {
        this.tMapper = tMapper;
        this.cMapper = cMapper;
        this.cService = cService;
        this.aService = aService;
        this.tService = tService;
        this.idempotencyService = idempotencyService;
    }

    @GetMapping("/money-transfer")
    public ResponseEntity<ApiResponse<MoneyTransferResponseDTO>> showMoneyTransferPage(Principal principal) {
        Customers customerEntity = getAuthenticatedCustomer(principal);
        CustomersDTO customer = cMapper.toDto(customerEntity);
        List<AccountsDTO> accList = customer.getAccounts();
        List<TransactionDTO> listT = tMapper.toDtoList(
                tService.getTransactionsByCustomerId(customerEntity.getCustomerId()));

        Set<String> recipientIbans = listT.stream()
                .map(TransactionDTO::getToIban)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, Accounts> recipientAccountsById = aService.findAccountsWithCustomerByIds(recipientIbans)
                .stream()
                .collect(Collectors.toMap(Accounts::getId, Function.identity(), (first, second) -> first));

        for (TransactionDTO t : listT) {
            Accounts toAccount = recipientAccountsById.get(t.getToIban());
            if (toAccount != null && toAccount.getCustomer() != null) {
                t.setRecipientName(toAccount.getCustomer().getName());
                t.setRecipientSurname(toAccount.getCustomer().getSurname());
            }
        }

        MoneyTransferResponseDTO mtrDto = new MoneyTransferResponseDTO();
        mtrDto.setAccountsList(accList);
        mtrDto.setCustomer(customer);
        mtrDto.setTransactionList(listT);

        return ResponseEntity.ok(ApiResponse.of(mtrDto));
    }

    @PostMapping("/transfer-process")
    public ResponseEntity<ApiResponse<TransactionDTO>> transferMoney(
            @Valid @RequestBody TransactionDTO tDto,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            Principal principal) {
        if (principal == null) {
            throw new InvalidAuthenticationException("Authenticated user not found!");
        }

        String username = principal.getName();
        String requestHash = idempotencyService.computeRequestHash(
                "/transfer-process",
                tDto.getFromAccountId(),
                tDto.getToIban(),
                tDto.getAmount(),
                tDto.getDescription()
        );

        return executeIdempotently(
                idempotencyKey,
                username,
                "/transfer-process",
                requestHash,
                tDto,
                () -> {
                    Accounts fromAcc = aService.findAccountById(tDto.getFromAccountId());
                    if (fromAcc.getCustomer() == null
                            || !username.equals(fromAcc.getCustomer().getUsername())) {
                        throw new AccessDeniedException("You do not have permission to transfer from this account.");
                    }
                    aService.transfer(
                            tDto.getFromAccountId(),
                            tDto.getToIban(),
                            tDto.getAmount(),
                            tDto.getDescription()
                    );
                }
        );
    }

    @PostMapping("/quick-transfer-process")
    public ResponseEntity<ApiResponse<QuickTransferDTO>> quickTransferMoney(
            @Valid @RequestBody QuickTransferDTO dto,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            Principal principal) {
        Customers customer = getAuthenticatedCustomer(principal);
        dto.setCustomerId(customer.getCustomerId());

        String requestHash = idempotencyService.computeRequestHash(
                "/quick-transfer-process",
                customer.getCustomerId(),
                dto.getToIban(),
                dto.getAmount()
        );

        return executeIdempotently(
                idempotencyKey,
                principal.getName(),
                "/quick-transfer-process",
                requestHash,
                dto,
                () -> aService.quickTransfer(dto.getCustomerId(), dto.getToIban(), dto.getAmount())
        );
    }

    private <T> ResponseEntity<ApiResponse<T>> executeIdempotently(
            String idempotencyKey,
            String username,
            String endpoint,
            String requestHash,
            T payload,
            Runnable action) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            action.run();
            return ResponseEntity.ok(ApiResponse.of(payload, TRANSFER_SUCCESS_MESSAGE));
        }

        IdempotencyResult lockResult;
        try {
            lockResult = idempotencyService.tryAcquireLock(idempotencyKey, username, endpoint, requestHash);
        } catch (DataIntegrityViolationException concurrentRace) {
            lockResult = idempotencyService.resolveExistingRecord(idempotencyKey, username, requestHash);
        }

        if (lockResult.replayed()) {
            String message = lockResult.responseMessage() != null
                    ? lockResult.responseMessage()
                    : TRANSFER_SUCCESS_MESSAGE;
            return ResponseEntity.status(lockResult.responseStatus())
                    .header(IDEMPOTENCY_REPLAYED_HEADER, "true")
                    .body(ApiResponse.of(payload, message));
        }

        try {
            action.run();
            idempotencyService.markCompleted(
                    idempotencyKey, username, HttpStatus.OK.value(), TRANSFER_SUCCESS_MESSAGE);
            return ResponseEntity.ok()
                    .header(IDEMPOTENCY_REPLAYED_HEADER, "false")
                    .body(ApiResponse.of(payload, TRANSFER_SUCCESS_MESSAGE));
        } catch (RuntimeException ex) {
            idempotencyService.releaseLock(idempotencyKey, username);
            throw ex;
        }
    }

    private Customers getAuthenticatedCustomer(Principal principal) {
        if (principal == null) {
            throw new InvalidAuthenticationException("Authenticated user not found!");
        }
        Customers customer = cService.findCustomerByUsername(principal.getName());
        if (customer == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }
        return customer;
    }
}
