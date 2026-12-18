package com.luketran.identity.entity;

import com.luketran.identity.enums.AuthFieldType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "account_auth", uniqueConstraints = {
        @UniqueConstraint(name = "uq_account_auth_field_type_value", columnNames = { "field_type", "field_value" })
})
public class AccountAuth {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "field_type", nullable = false)
    private AuthFieldType fieldType;

    @Column(name = "field_value", nullable = false, length = 200)
    private String fieldValue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
