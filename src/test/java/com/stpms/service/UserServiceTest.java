package com.stpms.service;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.User;
import com.stpms.repository.JdbcUserRepository;
import com.stpms.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    @Test
    void testUserServiceOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            UserRepository userRepository =
                    new JdbcUserRepository(connection);

            UserService userService =
                    new UserServiceImpl(userRepository);

            // Generate unique values to avoid conflicts between test runs.
            String suffix = String.valueOf(System.nanoTime());
            String username = "service_user_" + suffix;
            String email = "service_user_" + suffix + "@example.com";

            User createdUser = null;

            try {
                // 1. Create a user
                createdUser = userService.createUser(username, email);

                assertNotNull(createdUser);
                assertTrue(createdUser.getUserId() > 0);
                assertEquals(username, createdUser.getUsername());
                assertEquals(email, createdUser.getEmail());

                int userId = Math.toIntExact(createdUser.getUserId());

                // 2. Find user by ID
                var foundById = userService.getUserById((long) userId);

                assertTrue(foundById.isPresent());
                assertEquals(userId, foundById.get().getUserId());

                // 3. Find user by email
                var foundByEmail = userService.getUserByEmail(email);

                assertTrue(foundByEmail.isPresent());
                assertEquals(email, foundByEmail.get().getEmail());

                // 4. Find all users
                assertTrue(
                        userService.getAllUsers().stream()
                                .anyMatch(user -> user.getUserId() == userId)
                );

                // 5. Update the user
                String updatedUsername = "updated_" + username;
                String updatedEmail = "updated_" + email;

                createdUser.setUsername(updatedUsername);
                createdUser.setEmail(updatedEmail);

                User updatedUser = userService.updateUser(createdUser);

                assertNotNull(updatedUser);
                assertEquals(updatedUsername, updatedUser.getUsername());
                assertEquals(updatedEmail, updatedUser.getEmail());

                // Verify the update persisted in the database.
                var reloadedUser = userService.getUserById((long) userId);

                assertTrue(reloadedUser.isPresent());
                assertEquals(
                        updatedUsername,
                        reloadedUser.get().getUsername()
                );
                assertEquals(
                        updatedEmail,
                        reloadedUser.get().getEmail()
                );

                // 6. Delete the user
                boolean deleted = userService.deleteUser((long) userId);

                assertTrue(deleted);

                // 7. Verify the user no longer exists
                assertTrue(userService.getUserById((long) userId).isEmpty());
                assertTrue(
                        userService.getUserByEmail(updatedEmail).isEmpty()
                );

            } finally {
                // Clean up if an earlier assertion or operation fails.
                if (createdUser != null && createdUser.getUserId() > 0) {
                    userService.deleteUser(createdUser.getUserId());
                }
            }
        }
    }
}