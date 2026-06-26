package com.example.BankingApp.config;

import com.example.BankingApp.model.entity.Role;
import com.example.BankingApp.model.enums.RoleType;
import com.example.BankingApp.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public void run(String... args) {
        initializeRoles();
    }

    private void initializeRoles() {
        log.info("Initializing roles...");

        for (RoleType roleType : RoleType.values()) {
            if (!roleRepository.findByName(roleType).isPresent()) {
                Role role = new Role();
                role.setName(roleType);
                role.setDescription(getRoleDescription(roleType));
                role.setIsActive(true);
                roleRepository.save(role);
                log.info("Created role: {}", roleType);
            }
        }
        log.info("Roles initialization completed");
    }

    private String getRoleDescription(RoleType roleType) {
        switch (roleType) {
            case ROLE_ADMIN:
                return "System Administrator with full access";
            case ROLE_BANK_MANAGER:
                return "Bank Manager with managerial privileges";
            case ROLE_STAFF:
                return "Bank Staff with operational access";
            case ROLE_CUSTOMER:
                return "Bank Customer with basic access";
            default:
                return "Role description not available";
        }
    }
}