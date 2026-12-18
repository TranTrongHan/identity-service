package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.Setting;
import com.luketran.identity.entity.jpa.SettingJpaEntity;
import com.luketran.identity.enums.SettingCode;
import com.luketran.identity.repository.SettingRepository;
import com.luketran.identity.repository.jpa.SettingJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class SettingRepositoryAdapter implements SettingRepository {

    private final SettingJpaRepository jpaRepository;

    @Override
    public Optional<Setting> findByCode(SettingCode code) {
        return jpaRepository.findByCode(code.name())
                .map(this::toDomain);
    }

    private Setting toDomain(SettingJpaEntity entity) {
        Setting setting = new Setting();
        setting.setCode(entity.getCode());
        setting.setValue(entity.getValue());
        setting.setDescription(entity.getDescription());
        return setting;
    }
}
