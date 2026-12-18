package com.luketran.identity.mapper;

import com.luketran.identity.entity.AppPermission;
import com.luketran.identity.entity.jpa.AppPermissionJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AppPermissionMapper {
    AppPermission toDomain(AppPermissionJpaEntity entity);

    @Mapping(target = "app", ignore = true)
    AppPermissionJpaEntity toJpaEntity(AppPermission domain);
}

