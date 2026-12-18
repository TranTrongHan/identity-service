package com.luketran.identity.repository;

import com.luketran.identity.entity.Setting;
import com.luketran.identity.enums.SettingCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingRepository extends JpaRepository<Setting, String> {

    default String getValueOrDefault(SettingCode code) {
        return findById(code.name()).map(Setting::getValue).orElse(code.getDefaultValue());
    }

    default int getIntValueOrDefault(SettingCode code) {
        return Integer.parseInt(getValueOrDefault(code));
    }
}
