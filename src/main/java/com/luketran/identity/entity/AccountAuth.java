package com.luketran.identity.entity;

import com.luketran.identity.enums.AuthFieldType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hantran.boot.data.entity.BaseEntity;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "account_auth", uniqueConstraints = {
        @UniqueConstraint(name = "uq_account_auth_field_type_value", columnNames = { "field_type", "field_value" })
})
public class AccountAuth extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "field_type", nullable = false)
    private AuthFieldType fieldType;

    @Column(name = "field_value", nullable = false, length = 200)
    private String fieldValue;
}
