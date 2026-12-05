package com.brickkiln.management.customer.repository;

import com.brickkiln.management.customer.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByCustomerCode(String customerCode);

    boolean existsByCustomerCode(String customerCode);

    boolean existsByMobile(String mobile);

    Page<Customer> findByActive(boolean active, Pageable pageable);

    @Query("SELECT c FROM Customer c WHERE " +
            "(:active IS NULL OR c.active = :active) AND (" +
            ":keyword IS NULL OR :keyword = '' OR " +
            "c.name ILIKE CONCAT('%', :keyword, '%') OR " +
            "c.customerCode ILIKE CONCAT('%', :keyword, '%') OR " +
            "c.mobile ILIKE CONCAT('%', :keyword, '%') OR " +
            "c.village ILIKE CONCAT('%', :keyword, '%') OR " +
            "c.district ILIKE CONCAT('%', :keyword, '%'))")
    Page<Customer> searchCustomers(@Param("keyword") String keyword,
                                  @Param("active") Boolean active,
                                  Pageable pageable);
}
