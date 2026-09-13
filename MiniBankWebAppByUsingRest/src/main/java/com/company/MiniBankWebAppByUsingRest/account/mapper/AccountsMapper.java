package com.company.MiniBankWebAppByUsingRest.account.mapper;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankWebAppByUsingRest.account.dto.AccountsDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = {TransactionMapper.class})
public interface AccountsMapper {

    @Mapping(source = "customer.username", target = "customerUsername")
    @Mapping(target = "accountType", expression = "java(account.getClass().getSimpleName().replace(\"Account\", \"\"))")
    @Mapping(source = "customer.customerId", target = "customerId")
    AccountsDTO toDto(Accounts account);

    @Mapping(source = "customerId", target = "customer.customerId")
    Accounts toEntity(AccountsDTO accountDto);

    List<AccountsDTO> toDtoList(List<Accounts> accounts);
}
