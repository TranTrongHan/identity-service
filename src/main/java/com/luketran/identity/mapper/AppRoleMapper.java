package com.luketran.identity.mapper;

import com.luketran.identity.entity.AppRole;
import com.luketran.identity.entity.jpa.AppRoleJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AppRoleMapper {
    @Mapping(target = "permissionItems", ignore = true)
    AppRole toDomain(AppRoleJpaEntity entity);

    @Mapping(target = "permissionItems", ignore = true)
    @Mapping(target = "app", ignore = true)
    AppRoleJpaEntity toJpaEntity(AppRole domain);
}

