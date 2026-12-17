package com.wgl.depot.controller;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.service.AuthService;
import com.wgl.depot.service.RbacService;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class AuthController {

    private final AuthService authService;
    private final RbacService rbacService;

    public AuthController(AuthService authService, RbacService rbacService) {
        this.authService = authService;
        this.rbacService = rbacService;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "TSN Enterprises Depot Backend V1.0.3", "version", "V1.0.3");
    }

    @PostMapping(value = "/Token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public TokenResponse tokenForm(
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            @RequestParam(value = "grant_type", required = false) String grantType
    ) {
        return authService.authenticateForToken(username, password);
    }

    @PostMapping(value = "/Token", consumes = MediaType.APPLICATION_JSON_VALUE)
    public TokenResponse tokenJson(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", body.getOrDefault("user_code", ""));
        String password = body.getOrDefault("password", body.getOrDefault("user_pass", ""));
        return authService.authenticateForToken(username, password);
    }

    @PostMapping({
            "/api/CustomerPasswordCheck/GetCustomerPasswordCheck",
            "/api/UserPasswordCheck/GetUserPasswordCheck"
    })
    public List<UserDto> checkPassword(@RequestBody PasswordCheckRequest request) {
        return authService.checkUserPassword(request);
    }

    @GetMapping("/api/UserPasswordCheck/GetCurrentUser")
    public UserDto getCurrentUser(Authentication authentication) {
        return authService.getCurrentUser(authentication.getName());
    }

    @GetMapping("/api/UserPasswordCheck/GetExtendedProfile")
    public com.wgl.depot.dto.V103DepotDtos.UserProfileExtendedDto getExtendedProfile(Authentication authentication) {
        return authService.getExtendedProfile(authentication.getName());
    }

    @PostMapping("/api/UserCompany/SaveUserDepots/{userId}")
    public UserDto saveUserDepots(@PathVariable Long userId, @RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        @SuppressWarnings("unchecked")
        List<Number> raw = body.get("depotIds") instanceof List<?> l ? (List<Number>) l : List.of();
        List<Long> ids = raw.stream().map(Number::longValue).toList();
        boolean all = Boolean.TRUE.equals(body.get("allDepotsAccess"));
        return authService.saveUserDepots(userId, ids, all, auth);
    }

    @RequestMapping(value = "/api/UserCompany/GetUserMaster", method = {RequestMethod.GET, RequestMethod.POST})
    public List<UserDto> listUsers(Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return authService.listUsers();
    }

    @PostMapping("/api/UserCompany/SaveUser")
    public UserDto saveUser(@RequestBody SaveUserRequest req, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return authService.saveUser(req, auth);
    }

    @PostMapping({
            "/api/EmployeeLeave/EmployeeForgotPassword",
            "/api/UserPasswordCheck/ChangePassword"
    })
    public Map<String, Object> changePassword(
            @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {
        String actor = authentication != null ? authentication.getName() : null;
        return authService.changeOrResetPassword(request, actor);
    }
}
