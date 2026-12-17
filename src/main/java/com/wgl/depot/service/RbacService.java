package com.wgl.depot.service;

import com.wgl.depot.dto.V103DepotDtos.ActionPermissionDto;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RbacService {

    private final RoleRepository roleRepository;
    private final AppUserRepository userRepository;
    private final ActionPermissionRepository actionPermissionRepository;
    private final UserDepotRepository userDepotRepository;

    public RbacService(
            RoleRepository roleRepository,
            AppUserRepository userRepository,
            ActionPermissionRepository actionPermissionRepository,
            UserDepotRepository userDepotRepository
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.actionPermissionRepository = actionPermissionRepository;
        this.userDepotRepository = userDepotRepository;
    }

    public Map<String, String> getPermissionsForRole(String roleName) {
        Map<String, String> perms = new LinkedHashMap<>();
        if (roleName == null || roleName.isBlank()) return perms;

        Role role = resolveRole(roleName);
        if (role != null) {
            for (RolePermission rp : role.getPermissions()) {
                perms.put(rp.getModuleKey(), rp.getAccessLevel());
            }
        }
        return perms;
    }

    public Map<String, ActionPermissionDto> getActionPermissionsForRole(String roleName) {
        Map<String, ActionPermissionDto> map = new LinkedHashMap<>();
        Role role = resolveRole(roleName);
        if (role == null) return map;
        for (ActionPermission ap : actionPermissionRepository.findByRoleIdOrderByActionPermIdAsc(role.getRoleId())) {
            map.put(ap.getModuleKey(), new ActionPermissionDto(
                    ap.getActionPermId(),
                    ap.getRoleId(),
                    ap.getModuleKey(),
                    ap.isCanView(),
                    ap.isCanCreate(),
                    ap.isCanEdit(),
                    ap.isCanDeleteDraft(),
                    ap.isCanApprove(),
                    ap.isCanReject(),
                    ap.isCanCancel(),
                    ap.isCanExport(),
                    ap.isCanPrint(),
                    ap.isCanImport(),
                    ap.isCanReleaseHold(),
                    ap.isCanOverride(),
                    ap.isCanViewFinancial()
            ));
        }
        return map;
    }

    public Role resolveRole(String roleName) {
        if (roleName == null || roleName.isBlank()) return null;
        return roleRepository.findByRoleNameIgnoreCase(roleName.trim())
                .or(() -> roleRepository.findByRoleCodeIgnoreCase(roleName.trim()))
                .orElse(null);
    }

    public AppUser getActor(Authentication auth) {
        if (auth == null || auth.getName() == null) return null;
        return userRepository.findByIdentifier(auth.getName()).orElse(null);
    }

    public boolean isSystemAdmin(AppUser user) {
        return user != null && (user.getRole().equalsIgnoreCase("System Admin") || user.getRole().equalsIgnoreCase("ADMIN"));
    }

    public void require(Authentication auth, String moduleKey, String... allowedLevels) {
        AppUser user = getActor(auth);
        if (user == null) {
            throw new AccessDeniedException("Authentication required");
        }
        Map<String, String> perms = getPermissionsForRole(user.getRole());
        String actual = perms.getOrDefault(moduleKey, "NONE");
        for (String allowed : allowedLevels) {
            if (actual.equalsIgnoreCase(allowed)) {
                return;
            }
        }
        throw new AccessDeniedException(
                "Access denied: Role '" + user.getRole() + "' cannot perform this operation on " + moduleKey
        );
    }

    public boolean hasAction(Authentication auth, String moduleKey, String action) {
        AppUser user = getActor(auth);
        if (user == null) return false;
        if (isSystemAdmin(user)) return true;
        Role role = resolveRole(user.getRole());
        if (role == null) return false;
        Optional<ActionPermission> apOpt = actionPermissionRepository.findByRoleIdAndModuleKeyIgnoreCase(role.getRoleId(), moduleKey);
        if (apOpt.isEmpty()) {
            // Fallback to module access level
            String level = getPermissionsForRole(user.getRole()).getOrDefault(moduleKey, "NONE");
            return switch (action.toUpperCase()) {
                case "VIEW", "PRINT", "EXPORT" -> !"NONE".equalsIgnoreCase(level);
                case "CREATE", "EDIT" -> List.of("FULL", "CREATE", "LIMITED").contains(level.toUpperCase());
                default -> "FULL".equalsIgnoreCase(level);
            };
        }
        ActionPermission ap = apOpt.get();
        return switch (action.toUpperCase()) {
            case "VIEW" -> ap.isCanView();
            case "CREATE" -> ap.isCanCreate();
            case "EDIT" -> ap.isCanEdit();
            case "DELETE_DRAFT" -> ap.isCanDeleteDraft();
            case "APPROVE" -> ap.isCanApprove();
            case "REJECT" -> ap.isCanReject();
            case "CANCEL" -> ap.isCanCancel();
            case "EXPORT" -> ap.isCanExport();
            case "PRINT" -> ap.isCanPrint();
            case "IMPORT" -> ap.isCanImport();
            case "RELEASE_HOLD" -> ap.isCanReleaseHold();
            case "OVERRIDE" -> ap.isCanOverride();
            case "VIEW_FINANCIAL" -> ap.isCanViewFinancial();
            default -> false;
        };
    }

    public void requireAction(Authentication auth, String moduleKey, String action) {
        if (!hasAction(auth, moduleKey, action)) {
            AppUser user = getActor(auth);
            String role = user != null ? user.getRole() : "Anonymous";
            throw new AccessDeniedException("Permission denied: '" + role + "' lacks '" + action + "' on module '" + moduleKey + "'");
        }
    }

    public boolean canViewFinancialData(Authentication auth) {
        AppUser user = getActor(auth);
        if (user == null) return false;
        if (isSystemAdmin(user)) return true;
        return hasAction(auth, "dashboard", "VIEW_FINANCIAL") || hasAction(auth, "invoice", "VIEW_FINANCIAL");
    }

    public Set<Long> getAllowedDepotIds(Authentication auth) {
        AppUser user = getActor(auth);
        if (user == null) return Set.of();
        if (isSystemAdmin(user) || user.isAllDepotsAccess()) return Set.of(); // empty = unrestricted
        Set<Long> ids = new LinkedHashSet<>();
        for (UserDepot ud : userDepotRepository.findByUserId(user.getUserId())) {
            ids.add(ud.getDepotId());
        }
        if (user.getDepot() != null) {
            ids.add(user.getDepot().getDepotId());
        }
        return ids;
    }

    public boolean canAccessDepot(Authentication auth, Long depotId) {
        if (depotId == null) return true;
        AppUser user = getActor(auth);
        if (user == null) return false;
        if (isSystemAdmin(user) || user.isAllDepotsAccess()) return true;
        Set<Long> allowed = getAllowedDepotIds(auth);
        return allowed.isEmpty() || allowed.contains(depotId);
    }

    public void assertDepotAccess(Authentication auth, Long depotId, String depotName) {
        if (!canAccessDepot(auth, depotId)) {
            throw new AccessDeniedException("Depot access denied: user is not authorized for depot " + (depotName != null ? depotName : depotId));
        }
    }
}
