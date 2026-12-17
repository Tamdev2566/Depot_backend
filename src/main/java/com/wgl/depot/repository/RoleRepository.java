package com.wgl.depot.repository;

import com.wgl.depot.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByRoleNameIgnoreCase(String roleName);
    Optional<Role> findByRoleCodeIgnoreCase(String roleCode);
}
