package com.company.MiniBankWebAppByUsingRest.transaction.controller;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.ResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@CrossOrigin(origins = "*")
@RestController
public class TransactionHistoryRestController {

    private final CustomerServiceInter cService;
    private final CustomersMapper cMapper;
    private final TransactionMapper tMapper;
    private final TransactionServiceInter tService;

    public TransactionHistoryRestController(CustomerServiceInter cService, TransactionMapper tMapper, CustomersMapper cMapper, TransactionMapper tMapper1, TransactionServiceInter tService) {
        this.cMapper = cMapper;
        this.cService = cService;
        this.tMapper = tMapper1;
        this.tService = tService;
    }

    @GetMapping("/transaction-history")
    public ResponseEntity<ResponseDTO> showTransactionHistoryPage(Principal principal) {
        Customers customer = cService.findCustomerByUsername(principal.getName());

        List<TransactionDTO> customerTransactionHistory =tMapper.toDtoList( tService.getCustomerRecentTransactions(customer));
        for (TransactionDTO t : customerTransactionHistory) {
            t.setTransactionType(tService.resolveTransactionType(t.getFromAccountId(), t.getToIban(), customer.getAccounts()));
        }

        return ResponseEntity.ok(ResponseDTO.of(customerTransactionHistory));
    }
//    @GetMapping("/transaction-history")
//    public ResponseEntity<ResponseDTO> showTransactionHistoryPage(
//            @RequestParam(required = false) String keyword,
//            @RequestParam(required = false) String date,
//            @RequestParam(required = false) String type,
//            Principal principal
//    ) {
//        CustomersDTO customer = cMapper.toDto(cService.findCustomerByUsername(principal.getName()));
//
//        List<TransactionDTO> listT = tMapper.toDtoList(tService.getTransactionsByCustomerId(customer.getCustomerId()));
//
//        List<String> myAccountIds = new ArrayList<>();
//        for (AccountsDTO acc : customer.getAccounts()) {
//            myAccountIds.add(acc.getId());
//        }
//        for (TransactionDTO tDto : listT) {
//            boolean isFromMe = myAccountIds.contains(tDto.getFromAccountId());
//            boolean isToMe = myAccountIds.contains(tDto.getToIban());
//
//            if (isFromMe && isToMe) {
//                tDto.setTransactionType("INTERNAL");
//            } else if (isFromMe) {
//                tDto.setTransactionType("OUTGOING");
//            } else if (isToMe) {
//                tDto.setTransactionType("INCOMING");
//            }
//        }
//        List<TransactionDTO> filteredList = new ArrayList<>();
//        for (TransactionDTO t : listT) {
//            boolean matchKeyword = true;
//            boolean matchType = true;
//            boolean matchDate = true;
//            if (keyword != null && !keyword.trim().isEmpty()) {
//                String lowerKeyword = keyword.toLowerCase();
//                boolean inDesc = t.getDescription() != null && t.getDescription().toLowerCase().contains(lowerKeyword);
//                boolean inIban = t.getToIban() != null && t.getToIban().toLowerCase().contains(lowerKeyword);
//                if (!inDesc && !inIban) {
//                    matchKeyword = false;
//                }
//            }
//            if (type != null && !type.trim().isEmpty() && !"ALL".equalsIgnoreCase(type.trim())) {
//                if (t.getTransactionType() == null || !t.getTransactionType().equals(type)) {
//                    matchType = false;
//                }
//            }
//            if (date != null && !date.trim().isEmpty()) {
//                if (t.getTransactionDate() == null || !t.getTransactionDate().toLocalDate().toString().equals(date)) {
//                    matchDate = false;
//                }
//            }
//            if (matchDate && matchType && matchKeyword) {
//                filteredList.add(t);
//            }
//        }
//        TransactionHistoryResponseDTO thDto = new TransactionHistoryResponseDTO();
//
//        thDto.setCustomer(customer);
//        thDto.setFilteredList(filteredList);
//
//        return ResponseEntity.ok(ResponseDTO.of(thDto));
//
//    }

}
