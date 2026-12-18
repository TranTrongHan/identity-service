package com.luketran.identity.mapper;

import com.luketran.identity.entity.AppAccess;
import com.luketran.identity.entity.jpa.AppAccessJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring", uses = AppRoleMapper.class)
public interface AppAccessMapper {
    @Mapping(target = "app", ignore = true)
    @Mapping(target = "role", ignore = true)
    AppAccess toDomain(AppAccessJpaEntity entity);

    @Named("toDomainWithDetails")
    AppAccess toDomainWithDetails(AppAccessJpaEntity entity);

    @Mapping(target = "app", ignore = true)
    @Mapping(target = "role", ignore = true)
    AppAccessJpaEntity toJpaEntity(AppAccess domain);
}

