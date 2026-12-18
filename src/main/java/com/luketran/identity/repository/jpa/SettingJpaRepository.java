package com.luketran.identity.repository.jpa;

import com.luketran.identity.entity.jpa.SettingJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SettingJpaRepository extends JpaRepository<SettingJpaEntity, String> {

    Optional<SettingJpaEntity> findByCode(String code);
}
