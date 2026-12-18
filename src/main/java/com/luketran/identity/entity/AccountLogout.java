package com.luketran.identity.entity;

import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AccountLogout extends BaseEntity {
    private UUID accountId;
}
