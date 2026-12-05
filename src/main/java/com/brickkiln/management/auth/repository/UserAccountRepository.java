package com.brickkiln.management.auth.repository;

import com.brickkiln.management.auth.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @Query("SELECT u FROM UserAccount u LEFT JOIN FETCH u.roles r LEFT JOIN FETCH r.entitlements WHERE u.username = :username")
    Optional<UserAccount> findByUsernameWithRolesAndEntitlements(@Param("username") String username);

    Optional<UserAccount> findByUsername(String username);

    Optional<UserAccount> findByEmployeeId(Long employeeId);

    boolean existsByUsername(String username);

    boolean existsByEmployeeId(Long employeeId);
}
