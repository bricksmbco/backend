package com.brickkiln.management.auth.repository;

import com.brickkiln.management.auth.entity.Entitlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface EntitlementRepository extends JpaRepository<Entitlement, Long> {

    Optional<Entitlement> findByCode(String code);

    List<Entitlement> findByModule(String module);

    List<Entitlement> findAllByCodeIn(Set<String> codes);

    boolean existsByCode(String code);
}
