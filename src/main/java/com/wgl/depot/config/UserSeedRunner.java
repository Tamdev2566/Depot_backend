package com.wgl.depot.config;

import com.wgl.depot.entity.AppUser;
import com.wgl.depot.entity.DepotMaster;
import com.wgl.depot.repository.AppUserRepository;
import com.wgl.depot.repository.DepotMasterRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserSeedRunner implements CommandLineRunner {

    private final AppUserRepository appUserRepository;
    private final DepotMasterRepository depotMasterRepository;
    private final PasswordEncoder passwordEncoder;

    public UserSeedRunner(
            AppUserRepository appUserRepository,
            DepotMasterRepository depotMasterRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.depotMasterRepository = depotMasterRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        DepotMaster defaultDepot = depotMasterRepository.findByDepotCode("NPLH").orElse(null);

        seedIfMissing("admin", "Admin User", "admin@tsnenterprises.com", "admin123", "System Admin", defaultDepot);
        seedIfMissing("operator", "Depot Operator", "operator@tsnenterprises.com", "depot123", "Yard Supervisor", defaultDepot);
        seedIfMissing("surveyor", "IICL Surveyor", "surveyor@tsnenterprises.com", "survey123", "Surveyor", defaultDepot);
        seedIfMissing("accounts", "Accounts Officer", "accounts@tsnenterprises.com", "accounts123", "Accounts", defaultDepot);
    }

    private void seedIfMissing(
            String userCode,
            String userName,
            String email,
            String rawPassword,
            String role,
            DepotMaster depot
    ) {
        if (appUserRepository.findByIdentifier(userCode).isPresent()) {
            return;
        }
        AppUser u = new AppUser();
        u.setUserCode(userCode);
        u.setUserName(userName);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setCompanyId(1L);
        u.setCompanyName("TSN Enterprises Pvt Ltd");
        u.setDepot(depot);
        u.setAvatar("https://i.pravatar.cc/150?u=" + userCode);
        u.setActive(true);
        appUserRepository.save(u);
    }
}
