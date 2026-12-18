package com.luketran.identity.mapper;

import com.luketran.identity.entity.AccountAuth;
import com.luketran.identity.entity.jpa.AccountAuthJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AccountAuthMapper {
    AccountAuth toDomain(AccountAuthJpaEntity accountAuthJpaEntity);

    @Mapping(target = "account", ignore = true)
    AccountAuthJpaEntity toEntity(AccountAuth domain);
}

