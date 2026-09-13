package com.company.MiniBankWebAppByUsingRest.transaction.mapper;

import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TransactionMapper {

    @Mapping(source = "fromAccount.id", target = "fromAccountId")
    TransactionDTO toDto(Transaction transaction);

    @Mapping(source = "fromAccountId", target = "fromAccount.id")
    Transaction toEntity(TransactionDTO transactionDto);

    List<TransactionDTO> toDtoList(List<Transaction> transaction);

}
