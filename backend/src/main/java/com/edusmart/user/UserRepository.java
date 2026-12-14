package com.edusmart.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmailIgnoreCase(@Param("email") String email);

    @Query("select count(u) > 0 from User u where lower(u.email) = lower(:email)")
    boolean existsByEmailIgnoreCase(@Param("email") String email);

    @Query("""
            select u from User u
            where (:role is null or u.role.name = :role)
              and (:q is null or lower(u.email) like :q or lower(u.firstName) like :q or lower(u.lastName) like :q)
            """)
    Page<User> search(@Param("role") RoleName role, @Param("q") String q, Pageable pageable);

    long countByRoleName(RoleName name);
}
