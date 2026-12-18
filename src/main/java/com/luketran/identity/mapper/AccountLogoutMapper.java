package com.luketran.identity.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.luketran.identity.entity.AccountLogout;
import com.luketran.identity.entity.jpa.AccountLogoutJpaEntity;

@Mapper(componentModel = "spring")
public interface AccountLogoutMapper {
    AccountLogout toDomain(AccountLogoutJpaEntity jpaEntity);

    @Mapping(target = "account", ignore = true)
    AccountLogoutJpaEntity toJpaEntity(AccountLogout domain);
}

