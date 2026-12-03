package com.ticketsystem.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ticketsystem.model.User;
import com.ticketsystem.repository.UserRepository;
import com.ticketsystem.service.UserService;

class UserServiceTest {
    @Test
    void registersUsersAndRejectsDuplicateUsernames() {
        InMemoryUserRepository repository = new InMemoryUserRepository();
        UserService service = new UserService(repository);

        User registered = service.registerUser("alice", "secret", "USER");

        assertEquals(registered, service.getUserByUsername("alice").orElseThrow());
        assertEquals(registered, service.getUserById(registered.getUserId()));
        assertEquals(List.of(registered), service.getAllUsers());
        assertThrows(IllegalArgumentException.class,
                () -> service.registerUser("alice", "another-secret", "USER"));
    }

    @Test
    void loginDistinguishesValidCredentialsFromInvalidCredentials() {
        InMemoryUserRepository repository = new InMemoryUserRepository();
        UserService service = new UserService(repository);
        User user = service.registerUser("alice", "secret", "USER");

        assertEquals(Optional.of(user), service.login("alice", "secret"));
        assertTrue(service.login("alice", "wrong").isEmpty());
        assertTrue(service.login("missing", "secret").isEmpty());
    }

    @Test
    void passwordUpdateRequiresExistingUserAndMatchingOldPassword() {
        InMemoryUserRepository repository = new InMemoryUserRepository();
        UserService service = new UserService(repository);
        User user = service.registerUser("alice", "secret", "USER");

        assertTrue(service.updatePassword(user.getUserId(), "secret", "new-secret"));
        assertEquals("new-secret", service.getUserById(user.getUserId()).getPassword());
        assertFalse(service.updatePassword(user.getUserId(), "secret", "ignored"));
        assertFalse(service.updatePassword(UUID.randomUUID(), "secret", "ignored"));
        assertTrue(service.getUserByUsername("missing").isEmpty());
        assertEquals(null, service.getUserById(UUID.randomUUID()));
    }

    private static class InMemoryUserRepository extends UserRepository {
        private final Map<UUID, User> users = new HashMap<>();

        private InMemoryUserRepository() {
            super(null);
        }

        @Override
        public void save(User user) {
            users.put(user.getUserId(), user);
        }

        @Override
        public Optional<User> findById(UUID userId) {
            return Optional.ofNullable(users.get(userId));
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return users.values().stream()
                    .filter(user -> user.getUsername().equals(username))
                    .findFirst();
        }

        @Override
        public List<User> findAll() {
            return new ArrayList<>(users.values());
        }
    }
}
