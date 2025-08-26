package de.upteams.tasktracker.dev;

import de.upteams.tasktracker.user.entity.AppUser;
import de.upteams.tasktracker.user.entity.ConfirmationStatus;
import de.upteams.tasktracker.user.entity.Role;
import de.upteams.tasktracker.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
@Profile("dev")
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserService userService;
    private final BCryptPasswordEncoder passwordEncoder;

    private static final String DEFAULT_PASSWORD = "dev_TR_pass_007";

    private record TestUser(String email, Role role, ConfirmationStatus status) {}

    @Override
    public void run(String... args) {
        log.info("Running the data initializer for the profile 'dev'...");

        List<TestUser> testUsers = List.of(
                new TestUser("admin.confirmed@demo.local", Role.ROLE_ADMIN, ConfirmationStatus.CONFIRMED),
                new TestUser("user.confirmed@demo.local", Role.ROLE_USER, ConfirmationStatus.CONFIRMED),
                new TestUser("user.unconfirmed@demo.local", Role.ROLE_USER, ConfirmationStatus.UNCONFIRMED),
                new TestUser("user.banned@demo.local", Role.ROLE_USER, ConfirmationStatus.BANNED),
                new TestUser("admin.unconfirmed@demo.local", Role.ROLE_ADMIN, ConfirmationStatus.UNCONFIRMED)
        );

        String hashedPassword = passwordEncoder.encode(DEFAULT_PASSWORD);

        for (TestUser testUser : testUsers) {
            if (userService.getByEmail(testUser.email()).isEmpty()) {
                AppUser newUser = new AppUser();
                newUser.setEmail(testUser.email());
                newUser.setPassword(hashedPassword);
                newUser.setRole(testUser.role());
                newUser.setConfirmationStatus(testUser.status());
                userService.saveOrUpdate(newUser);
                log.info("Test user created: email={}, role={}, status={}",
                        newUser.getEmail(), newUser.getRole(), newUser.getConfirmationStatus());
            } else {
                log.info("User with email {} already exists, pass.", testUser.email());
            }
        }

        log.info("Data initialization complete.");
    }
}