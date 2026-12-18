package com.luketran.identity.entity;

import com.luketran.identity.enums.AuthFieldType;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class AccountAuth extends BaseEntity {

    private UUID accountId;

    private AuthFieldType fieldType;

    private String fieldValue;
}
