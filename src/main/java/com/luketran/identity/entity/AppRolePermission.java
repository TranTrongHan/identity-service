package com.luketran.identity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hantran.boot.data.entity.BaseEntity;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "app_role_permission", uniqueConstraints = {
        @UniqueConstraint(name = "uq_app_role_permission_role_perm", columnNames = {"role_id", "permission_id"})
})
public class AppRolePermission extends BaseEntity {

    @Column(name = "app_id", nullable = false)
    private UUID appId;

    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    @Column(name = "permission_id", nullable = false)
    private UUID permissionId;
}
