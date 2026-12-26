
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.PlatformRole;
import com.smartbill_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByIdAndActiveTrue(Long id);

    // Super Admin Dashboard counts
    long countByPlatformRole(PlatformRole platformRole);

    long countByActiveTrueAndPlatformRole(PlatformRole platformRole);

    long countByActiveFalseAndPlatformRole(PlatformRole platformRole);

    @Query("""
    SELECT u FROM User u
    WHERE (:search IS NULL OR
           LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')) OR
           LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
      AND (:active IS NULL OR u.active = :active)
      AND (:role IS NULL OR u.platformRole = :role)
    """)
    Page<User> searchPlatformUsers(
            @Param("search") String search,
            @Param("active") Boolean active,
            @Param("role") PlatformRole role,
            Pageable pageable
    );


}
