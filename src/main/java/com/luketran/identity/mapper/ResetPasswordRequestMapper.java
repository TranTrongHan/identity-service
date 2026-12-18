package com.luketran.identity.mapper;

import com.luketran.identity.entity.ResetPasswordRequest;
import com.luketran.identity.entity.jpa.ResetPasswordRequestJpaEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ResetPasswordRequestMapper {

    ResetPasswordRequest toDomain(ResetPasswordRequestJpaEntity entity);

    ResetPasswordRequestJpaEntity toJpaEntity(ResetPasswordRequest domain);
}
