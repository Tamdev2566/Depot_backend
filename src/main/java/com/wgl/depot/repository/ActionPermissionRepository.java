package com.wgl.depot.repository;

import com.wgl.depot.entity.ActionPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ActionPermissionRepository extends JpaRepository<ActionPermission, Long> {
    List<ActionPermission> findByRoleIdOrderByActionPermIdAsc(Long roleId);
    Optional<ActionPermission> findByRoleIdAndModuleKeyIgnoreCase(Long roleId, String moduleKey);
}
