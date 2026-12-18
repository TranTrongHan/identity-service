package com.luketran.identity.mapper;

import com.luketran.identity.entity.AppRolePermission;
import com.luketran.identity.entity.jpa.AppRolePermissionJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AppRolePermissionMapper {
    AppRolePermission toDomain(AppRolePermissionJpaEntity entity);

    @Mapping(target = "role", ignore = true)
    @Mapping(target = "permission", ignore = true)
    AppRolePermissionJpaEntity toJpaEntity(AppRolePermission domain);
}
