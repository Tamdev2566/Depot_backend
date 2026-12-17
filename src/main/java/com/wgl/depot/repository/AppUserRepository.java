package com.wgl.depot.repository;

import com.wgl.depot.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    @Query("SELECT u FROM AppUser u WHERE LOWER(u.email) = LOWER(:identifier) OR LOWER(u.userCode) = LOWER(:identifier)")
    Optional<AppUser> findByIdentifier(@Param("identifier") String identifier);
    Optional<AppUser> findByUserCodeIgnoreCase(String userCode);
    Optional<AppUser> findByEmailIgnoreCase(String email);
}
