package com.company.MiniBankWebAppByUsingRest.customer.mapper;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankWebAppByUsingRest.account.dto.AccountsDTO;
import com.company.MiniBankWebAppByUsingRest.account.mapper.AccountsMapper;
import com.company.MiniBankWebAppByUsingRest.auth.dto.RegisterDTO;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = {AccountsMapper.class})
public interface CustomersMapper {

    CustomersDTO toDto(Customers customer);

    @Mapping(target = "accounts", ignore = true)
    Customers toEntity(CustomersDTO customerDto);

    CustomersDTO toDtoFromRegister(RegisterDTO dto);

    List<Accounts> toEntityList(List<AccountsDTO> accounts);
}
