
package com.stpms.repository;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.User;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class UserRepositoryTest {

    @Test
    void testUserRepositoryOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            UserRepository userRepository =
                    new JdbcUserRepository(connection);

            User savedUser = null;

            try {
                // 1. Create and save a user
                User user = new User(
                        "testuser01",
                        "testuser01@example.com"
                );

                savedUser = userRepository.save(user);

                assertNotNull(savedUser);
                assertTrue(savedUser.getUserId() > 0);

                assertEquals(
                        "testuser01",
                        savedUser.getUsername()
                );

                assertEquals(
                        "testuser01@example.com",
                        savedUser.getEmail()
                );

                // 2. Find user by ID
                Optional<User> foundUser =
                        userRepository.findById(
                                savedUser.getUserId()
                        );

                assertTrue(foundUser.isPresent());

                assertEquals(
                        savedUser.getUserId(),
                        foundUser.get().getUserId()
                );

                assertEquals(
                        "testuser01",
                        foundUser.get().getUsername()
                );

                // 3. Find user by email
                Optional<User> foundByEmail =
                        userRepository.findByEmail(
                                savedUser.getEmail()
                        );

                assertTrue(foundByEmail.isPresent());

                assertEquals(
                        savedUser.getUserId(),
                        foundByEmail.get().getUserId()
                );

                assertEquals(
                        "testuser01@example.com",
                        foundByEmail.get().getEmail()
                );

                // 4. Find all users
                List<User> allUsers = userRepository.findAll();

                User finalSavedUser = savedUser;
                assertTrue(
                        allUsers.stream().anyMatch(
                                u -> u.getUserId()
                                        == finalSavedUser.getUserId()
                        )
                );

                // 5. Update user details
                savedUser.setUsername("updated_testuser01");
                savedUser.setEmail(
                        "updated_testuser01@example.com"
                );

                User updatedUser =
                        userRepository.update(savedUser);

                assertNotNull(updatedUser);

                assertEquals(
                        "updated_testuser01",
                        updatedUser.getUsername()
                );

                assertEquals(
                        "updated_testuser01@example.com",
                        updatedUser.getEmail()
                );

                // 6. Verify the update was persisted
                Optional<User> reloadedUser =
                        userRepository.findById(
                                savedUser.getUserId()
                        );

                assertTrue(reloadedUser.isPresent());

                assertEquals(
                        "updated_testuser01",
                        reloadedUser.get().getUsername()
                );

                assertEquals(
                        "updated_testuser01@example.com",
                        reloadedUser.get().getEmail()
                );

                // 7. Check that the user exists
                assertTrue(
                        userRepository.existsById(
                                savedUser.getUserId()
                        )
                );

                // 8. Delete the user
                boolean deleted = userRepository.deleteById(
                        savedUser.getUserId()
                );

                assertTrue(deleted);

                // 9. Verify deletion
                assertFalse(
                        userRepository.existsById(
                                savedUser.getUserId()
                        )
                );

                assertTrue(
                        userRepository.findById(
                                savedUser.getUserId()
                        ).isEmpty()
                );

                assertTrue(
                        userRepository.findByEmail(
                                "updated_testuser01@example.com"
                        ).isEmpty()
                );

            } finally {

                // Clean up test data if the test fails
                if (savedUser != null
                        && userRepository.existsById(
                        savedUser.getUserId())) {

                    userRepository.deleteById(
                            savedUser.getUserId()
                    );
                }
            }
        }
    }
}
