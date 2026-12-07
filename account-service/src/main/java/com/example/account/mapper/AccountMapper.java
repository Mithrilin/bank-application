package com.example.account.mapper;

import com.example.account.dto.AccountDto;
import com.example.account.dto.EditAccountRequest;
import com.example.account.dto.ShortAccountDto;
import com.example.account.model.Account;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

import java.util.List;

import static org.mapstruct.NullValuePropertyMappingStrategy.IGNORE;

@Mapper(componentModel = "spring")
public interface AccountMapper {

    AccountDto toAccountDto(Account account);

    ShortAccountDto toShortAccountDto(Account account);

    @BeanMapping(nullValuePropertyMappingStrategy = IGNORE)
    void updateAccount(@MappingTarget Account account, EditAccountRequest request);

    List<ShortAccountDto> toShortAccountDtoList(List<Account> accountList);
}
