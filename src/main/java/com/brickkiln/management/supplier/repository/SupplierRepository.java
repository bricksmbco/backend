package com.brickkiln.management.supplier.repository;

import com.brickkiln.management.supplier.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    Optional<Supplier> findBySupplierCode(String supplierCode);
    boolean existsByMobile(String mobile);
    boolean existsBySupplierCode(String supplierCode);

    @Query("SELECT s FROM Supplier s WHERE s.supplierType = :type")
    Page<Supplier> findBySupplierType(@Param("type") Supplier.SupplierType type, Pageable pageable);

    @Query("SELECT s FROM Supplier s WHERE (LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.supplierCode) LIKE LOWER(CONCAT('%', :search, '%'))) AND s.active = :active")
    Page<Supplier> searchSuppliers(@Param("search") String search, @Param("active") boolean active, Pageable pageable);
}
