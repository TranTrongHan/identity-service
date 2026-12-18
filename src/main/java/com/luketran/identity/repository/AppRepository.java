package com.luketran.identity.repository;

import com.luketran.identity.entity.App;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppRepository extends JpaRepository<App, UUID> {

    Optional<App> findByIdAndDeletedAtIsNull(UUID id);

    Optional<App> findByCodeAndDeletedAtIsNull(String code);

    List<App> findAllByDeletedAtIsNull();
}
