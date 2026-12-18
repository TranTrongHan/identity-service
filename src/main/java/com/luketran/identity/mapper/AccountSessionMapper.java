package com.luketran.identity.mapper;

import com.luketran.identity.entity.AccountSession;
import com.luketran.identity.entity.jpa.AccountSessionJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface AccountSessionMapper {
    @Mapping(target = "app", ignore = true)
    AccountSession toDomain(AccountSessionJpaEntity jpaEntity);

    @Named("toDomainWithDetails")
    AccountSession toDomainWithDetails(AccountSessionJpaEntity jpaEntity);

    @Mapping(target = "app", ignore = true)
    @Mapping(target = "account", ignore = true)
    AccountSessionJpaEntity toEntity(AccountSession entity);
}

