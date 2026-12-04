package com.school.management.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that JPA can connect to the existing school_management database
 * and read the seeded roles through the new entities and repositories.
 */
@SpringBootTest
class RepositorySmokeTest {

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void existingRolesAreReadableThroughJpa() {
        assertTrue(roleRepository.count() >= 4,
                "Expected at least the four seeded roles in the database");
        assertTrue(roleRepository.findByRoleName("ADMIN").isPresent(),
                "Expected the ADMIN role to exist");
    }
}
