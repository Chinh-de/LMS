package com.lms.infrastructure.persistence.identity;

import com.lms.domain.identity.user.SystemRole;
import com.lms.domain.identity.user.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface UserSpringDataRepository extends JpaRepository<UserJpaEntity, UUID> {

    Optional<UserJpaEntity> findByEmail(String email);

    // locate tìm chuỗi theo nghĩa đen, nên % và _ người dùng gõ không thành ký tự đại diện
    @Query("""
            select u from UserJpaEntity u
            where (:text = '' or locate(:text, lower(u.email)) > 0 or locate(:text, lower(u.displayName)) > 0)
              and (:role is null or u.role = :role)
              and (:status is null or u.status = :status)""")
    Page<UserJpaEntity> search(@Param("text") String text, @Param("role") SystemRole role,
                               @Param("status") UserStatus status, Pageable pageable);
}
