package com.luketran.identity.mapper;

import com.luketran.identity.entity.AppGoogleState;
import com.luketran.identity.entity.jpa.AppGoogleStateJpaEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AppGoogleStateMapper {

    AppGoogleState toDomain(AppGoogleStateJpaEntity entity);

    AppGoogleStateJpaEntity toJpaEntity(AppGoogleState domain);
}
