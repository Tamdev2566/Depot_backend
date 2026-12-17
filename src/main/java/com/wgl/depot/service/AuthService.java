package com.wgl.depot.service;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.entity.AppUser;
import com.wgl.depot.entity.DepotMaster;
import com.wgl.depot.entity.UserDepot;
import com.wgl.depot.repository.AppUserRepository;
import com.wgl.depot.repository.DepotMasterRepository;
import com.wgl.depot.repository.UserDepotRepository;
import com.wgl.depot.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AuthService {

    private final AppUserRepository userRepo;
    private final DepotMasterRepository depotRepo;
    private final UserDepotRepository userDepotRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RbacService rbacService;
    private final AuditLogService auditLogService;

    public AuthService(
            AppUserRepository userRepo,
            DepotMasterRepository depotRepo,
            UserDepotRepository userDepotRepo,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RbacService rbacService,
            AuditLogService auditLogService
    ) {
        this.userRepo = userRepo;
        this.depotRepo = depotRepo;
        this.userDepotRepo = userDepotRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rbacService = rbacService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public TokenResponse authenticateForToken(String identifier, String rawPassword) {
        if (identifier == null || identifier.isBlank() || rawPassword == null) {
            throw new BadCredentialsException("Username and password are required");
        }
        String key = identifier.trim();
        Optional<AppUser> opt = userRepo.findByIdentifier(key);
        if (opt.isEmpty()) {
            auditLogService.logDirect(key, "UNKNOWN", "AUTH", "FAILED_LOGIN", "AppUser", key, "Failed login (unknown account)");
            throw new BadCredentialsException("Invalid username or password");
        }

        AppUser user = opt.get();
        if (!user.isActive()) {
            auditLogService.logDirect(user.getUserCode(), user.getRole(), "AUTH", "FAILED_LOGIN", "AppUser", String.valueOf(user.getUserId()), "Account is inactive");
            throw new BadCredentialsException("Account is deactivated. Contact System Admin.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            auditLogService.logDirect(user.getUserCode(), user.getRole(), "AUTH", "LOGIN_BLOCKED", "AppUser", String.valueOf(user.getUserId()), "Blocked login attempt during temporary lockout");
            throw new BadCredentialsException("Account temporarily locked due to multiple failed attempts. Retry after " + user.getLockedUntil().toLocalTime().withNano(0));
        }

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            int fails = (user.getFailedAttempts() != null ? user.getFailedAttempts() : 0) + 1;
            user.setFailedAttempts(fails);
            if (fails >= 5) {
                user.setLockedUntil(now.plusMinutes(15));
                auditLogService.logDirect(user.getUserCode(), user.getRole(), "AUTH", "ACCOUNT_LOCKED", "AppUser", String.valueOf(user.getUserId()), "Account locked for 15 minutes after 5 failed attempts");
            } else {
                auditLogService.logDirect(user.getUserCode(), user.getRole(), "AUTH", "FAILED_LOGIN", "AppUser", String.valueOf(user.getUserId()), "Invalid password attempt " + fails + "/5");
            }
            userRepo.save(user);
            throw new BadCredentialsException("Invalid username or password");
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userRepo.save(user);

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("role", user.getRole());
        claims.put("userId", user.getUserId());
        claims.put("userCode", user.getUserCode());
        claims.put("depotId", user.getDepot() != null ? user.getDepot().getDepotId() : 1L);
        String token = jwtService.generateToken(user.getEmail(), claims);
        auditLogService.logDirect(user.getUserCode(), user.getRole(), "AUTH", "LOGIN", "AppUser", String.valueOf(user.getUserId()),
                "User " + user.getUserName() + " signed in");
        return new TokenResponse(token, "bearer", jwtService.getExpirationSeconds(), user.getUserName(), user.getRole());
    }

    @Transactional
    public List<UserDto> checkUserPassword(PasswordCheckRequest req) {
        String identifier = req.userCode();
        authenticateForToken(identifier, req.userPass());
        AppUser user = userRepo.findByIdentifier(identifier.trim())
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        return List.of(toDto(user));
    }

    public UserDto getCurrentUser(String identifier) {
        AppUser user = userRepo.findByIdentifier(identifier)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        return toDto(user);
    }

    public List<UserDto> listUsers() {
        return userRepo.findAll().stream()
                .sorted(Comparator.comparing(AppUser::getUserId))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public UserDto saveUser(SaveUserRequest req, Authentication auth) {
        boolean isNew = req.userId() == null;
        AppUser entity = req.userId() != null
                ? userRepo.findById(req.userId()).orElse(new AppUser())
                : new AppUser();

        String prevSummary = isNew ? null : entity.getUserCode() + " / " + entity.getRole() + " / active=" + entity.isActive();

        if (req.userCode() != null && !req.userCode().isBlank()) {
            String code = req.userCode().trim();
            userRepo.findByUserCodeIgnoreCase(code).ifPresent(existing -> {
                if (entity.getUserId() == null || !existing.getUserId().equals(entity.getUserId())) {
                    throw new IllegalStateException("User code already exists: " + code);
                }
            });
            entity.setUserCode(code);
        }
        if (req.userName() != null && !req.userName().isBlank()) {
            entity.setUserName(req.userName().trim());
        }
        if (req.email() != null && !req.email().isBlank()) {
            String em = req.email().trim();
            userRepo.findByEmailIgnoreCase(em).ifPresent(existing -> {
                if (entity.getUserId() == null || !existing.getUserId().equals(entity.getUserId())) {
                    throw new IllegalStateException("Email already exists: " + em);
                }
            });
            entity.setEmail(em);
        }
        if (req.role() != null && !req.role().isBlank()) {
            entity.setRole(req.role().trim());
            entity.setAllDepotsAccess("System Admin".equalsIgnoreCase(entity.getRole()));
        }
        if (entity.getCompanyName() == null) {
            entity.setCompanyName("TSN Enterprises Pvt Ltd");
        }
        if (req.depotId() != null) {
            DepotMaster depot = depotRepo.findById(req.depotId()).orElse(null);
            entity.setDepot(depot);
        } else if (entity.getDepot() == null) {
            entity.setDepot(depotRepo.findByIsActiveTrueOrderByDepotNameAsc().stream().findFirst().orElse(null));
        }
        if (req.password() != null && !req.password().isBlank()) {
            entity.setPasswordHash(passwordEncoder.encode(req.password()));
            entity.setPasswordUpdatedAt(LocalDateTime.now());
        } else if (isNew) {
            throw new IllegalArgumentException("Password is required for a new user account");
        }
        if (req.active() != null) {
            entity.setActive(req.active());
        }

        AppUser saved = userRepo.save(entity);
        if (saved.getDepot() != null) {
            List<UserDepot> existing = userDepotRepo.findByUserId(saved.getUserId());
            boolean hasPrimary = existing.stream().anyMatch(ud -> ud.getDepotId().equals(saved.getDepot().getDepotId()));
            if (!hasPrimary) {
                UserDepot ud = new UserDepot();
                ud.setUserId(saved.getUserId());
                ud.setDepotId(saved.getDepot().getDepotId());
                ud.setDefault(true);
                userDepotRepo.save(ud);
            }
        }

        auditLogService.logDetailed(auth, null, "USER_MANAGEMENT", isNew ? "CREATE_USER" : "UPDATE_USER", "AppUser",
                String.valueOf(saved.getUserId()), prevSummary, saved.getUserCode() + " / " + saved.getRole() + " / active=" + saved.isActive(),
                null, null, "SUCCESS",
                (isNew ? "Created" : "Updated") + " user " + saved.getUserCode() + " (" + saved.getRole() + ")");
        return toDto(saved);
    }

    @Transactional
    public UserDto saveUserDepots(Long userId, List<Long> depotIds, boolean allDepotsAccess, Authentication auth) {
        AppUser user = userRepo.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setAllDepotsAccess(allDepotsAccess);
        userDepotRepo.deleteByUserId(userId);
        if (depotIds != null) {
            boolean first = true;
            for (Long dId : depotIds) {
                UserDepot ud = new UserDepot();
                ud.setUserId(userId);
                ud.setDepotId(dId);
                ud.setDefault(first);
                userDepotRepo.save(ud);
                if (first) {
                    user.setDepot(depotRepo.findById(dId).orElse(user.getDepot()));
                    first = false;
                }
            }
        }
        AppUser saved = userRepo.save(user);
        auditLogService.log(auth, "USER_MANAGEMENT", "ASSIGN_DEPOTS", "AppUser", String.valueOf(userId),
                "Updated depot access for " + saved.getUserCode() + " (allDepots=" + allDepotsAccess + ")");
        return toDto(saved);
    }

    @Transactional
    public Map<String, Object> changeOrResetPassword(ChangePasswordRequest req, String authenticatedIdentifier) {
        String identifier = (authenticatedIdentifier != null && !authenticatedIdentifier.isBlank())
                ? authenticatedIdentifier
                : req.userCode();

        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("Username or email is required");
        }
        AppUser user = userRepo.findByIdentifier(identifier.trim())
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        if (req.oldPassword() != null && !req.oldPassword().isBlank()) {
            if (!passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
                throw new BadCredentialsException("Current password is incorrect");
            }
        } else if (authenticatedIdentifier == null || authenticatedIdentifier.isBlank()) {
            throw new IllegalArgumentException("Current password is required to verify identity");
        }
        if (req.newPassword() == null || req.newPassword().trim().length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters");
        }

        user.setPasswordHash(passwordEncoder.encode(req.newPassword().trim()));
        user.setPasswordUpdatedAt(LocalDateTime.now());
        userRepo.save(user);
        auditLogService.logDirect(user.getUserCode(), user.getRole(), "AUTH", "PASSWORD_CHANGE", "AppUser", String.valueOf(user.getUserId()),
                "Password updated for " + user.getUserCode());
        return Map.of("success", true, "message", "Password updated successfully");
    }

    public UserDto toDto(AppUser u) {
        Map<String, String> permissions = rbacService.getPermissionsForRole(u.getRole());
        DepotMaster d = u.getDepot();
        return new UserDto(
                u.getUserId(),
                u.getUserCode(),
                u.getUserName(),
                u.getEmail(),
                u.getRole(),
                u.getCompanyId(),
                u.getCompanyName(),
                d != null ? d.getDepotId() : 1L,
                d != null ? d.getDepotName() : "North Port Logistics Hub",
                u.getAvatar(),
                u.isActive(),
                permissions
        );
    }

    public com.wgl.depot.dto.V103DepotDtos.UserProfileExtendedDto getExtendedProfile(String identifier) {
        AppUser u = userRepo.findByIdentifier(identifier).orElseThrow(() -> new BadCredentialsException("User not found"));
        DepotMaster d = u.getDepot();
        List<Long> depotIds = userDepotRepo.findByUserId(u.getUserId()).stream().map(UserDepot::getDepotId).toList();
        return new com.wgl.depot.dto.V103DepotDtos.UserProfileExtendedDto(
                u.getUserId(),
                u.getUserCode(),
                u.getUserName(),
                u.getEmail(),
                u.getRole(),
                u.getCompanyId(),
                u.getCompanyName(),
                d != null ? d.getDepotId() : 1L,
                d != null ? d.getDepotName() : "North Port Logistics Hub",
                u.isAllDepotsAccess() || "System Admin".equalsIgnoreCase(u.getRole()),
                depotIds,
                rbacService.getPermissionsForRole(u.getRole()),
                rbacService.getActionPermissionsForRole(u.getRole())
        );
    }
}
