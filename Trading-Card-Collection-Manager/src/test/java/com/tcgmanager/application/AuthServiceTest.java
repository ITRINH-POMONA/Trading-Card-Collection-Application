package com.tcgmanager.application;

import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;
import com.tcgmanager.testsupport.Fakes.InMemoryDeviceSessionStore;
import com.tcgmanager.testsupport.Fakes.InMemorySessionTokenRepository;
import com.tcgmanager.testsupport.Fakes.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Accounts and access: FR-1 to FR-4, A-2, A-3. */
@DisplayName("AuthService")
class AuthServiceTest {

    private InMemoryUserRepository users;
    private InMemoryDeviceSessionStore device;
    private InMemorySessionTokenRepository tokens;
    private SessionTokens sessionTokens;
    private PasswordHasher hasher;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        device = new InMemoryDeviceSessionStore();
        tokens = new InMemorySessionTokenRepository();
        sessionTokens = new SessionTokens();
        hasher = new PasswordHasher();
        auth = new AuthService(users, hasher, device, tokens, sessionTokens);
    }

    /** A fresh AuthService on the same device and database, as if the app were reopened. */
    private AuthService reopen() { return new AuthService(users, hasher, device, tokens, sessionTokens); }

    @Nested
    @Tag("FR-4")
    @DisplayName("FR-4: registration")
    class Registration {
        @Test
        @DisplayName("[FR-4] a new user can register and then log in")
        void registerThenLogin() {
            User u = auth.register("ash", "pikachu1");
            assertNotNull(u);
            assertEquals("ash", u.getUsername());
            assertNotNull(auth.login("ash", "pikachu1", false));
        }

        @Test
        @Tag("A-2")
        @DisplayName("[FR-4][A-2] registration always creates a COLLECTOR, never a maintainer")
        void registerIsCollector() {
            assertEquals(Role.COLLECTOR, auth.register("misty", "starmie1").getRole());
        }

        @Test
        @DisplayName("[FR-4] a username cannot be registered twice")
        void duplicateUsername() {
            auth.register("brock", "onix1234");
            assertThrows(IllegalArgumentException.class, () -> auth.register("brock", "other123"));
        }

        @Test
        @DisplayName("[FR-4] blank usernames or passwords are refused")
        void blankRefused() {
            assertThrows(IllegalArgumentException.class, () -> auth.register("", "pw123456"));
            assertThrows(IllegalArgumentException.class, () -> auth.register("gary", ""));
        }

        @Test
        @Tag("NFR-2")
        @DisplayName("[FR-4][NFR-2] the saved user stores a salted hash, not the password")
        void storesHash() {
            User u = auth.register("oak", "professor1");
            User stored = users.findByUsername("oak");
            assertNotEquals("professor1", stored.getPasswordHash());
            assertTrue(hasher.verify("professor1", stored.getPasswordHash()));
            assertEquals(u.getUserId(), stored.getUserId());
        }
    }

    @Nested
    @Tag("FR-1")
    @DisplayName("FR-1: login and role")
    class Login {
        @Test
        @DisplayName("[FR-1] at launch with no remembered session, resumeSession() is null so the login screen shows")
        void loginScreenOnFirstLaunch() {
            assertNull(auth.resumeSession());
        }

        @Test
        @DisplayName("[FR-1] wrong password is refused and creates no session")
        void wrongPassword() {
            auth.register("ash", "pikachu1");
            assertThrows(SecurityException.class, () -> auth.login("ash", "wrong", true));
            assertTrue(device.load().isEmpty());
        }

        @Test
        @DisplayName("[FR-1] unknown user is refused")
        void unknownUser() {
            assertThrows(SecurityException.class, () -> auth.login("nobody", "pw", false));
        }

        @Test
        @DisplayName("[FR-1] the session carries the account's role (collector)")
        void collectorRole() {
            auth.register("ash", "pikachu1");
            Session s = auth.login("ash", "pikachu1", false);
            assertEquals(Role.COLLECTOR, s.getRole());
            assertEquals("ash", s.getUser().getUsername());
        }

        @Test
        @Tag("A-2")
        @DisplayName("[FR-1][A-2] the seeded maintainer logs in with the MAINTAINER role")
        void maintainerRole() {
            auth.ensureMaintainerSeeded("admin", "admin-pass");
            Session s = auth.login("admin", "admin-pass", false);
            assertEquals(Role.MAINTAINER, s.getRole());
        }

        @Test
        @Tag("A-2")
        @DisplayName("[A-2] seeding the maintainer twice does not create a second account or reset its password")
        void seedingIsIdempotent() {
            auth.ensureMaintainerSeeded("admin", "admin-pass");
            int count = users.byId.size();
            auth.ensureMaintainerSeeded("admin", "different");
            assertEquals(count, users.byId.size());
            assertNotNull(auth.login("admin", "admin-pass", false));
        }
    }

    @Nested
    @Tag("FR-2")
    @DisplayName("FR-2: remembered login")
    class Remember {
        @Test
        @DisplayName("[FR-2] after 'remember me', reopening the app resumes the session without a login")
        void remembered() {
            auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            Session resumed = reopen().resumeSession();
            assertNotNull(resumed);
            assertEquals("ash", resumed.getUser().getUsername());
            assertEquals(Role.COLLECTOR, resumed.getRole());
        }

        @Test
        @DisplayName("[FR-2] without 'remember me', reopening asks for login again")
        void notRemembered() {
            auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", false);
            assertTrue(device.load().isEmpty());
            assertNull(reopen().resumeSession());
        }

        @Test
        @Tag("A-3")
        @Tag("NFR-2")
        @DisplayName("[FR-2][A-3][NFR-2] the device stores only a token, never the password or its hash")
        void deviceStoresOnlyToken() {
            User u = auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            String token = device.load().orElseThrow();
            assertFalse(token.contains("pikachu1"));
            assertFalse(token.contains(users.findById(u.getUserId()).getPasswordHash()));
        }

        @Test
        @DisplayName("[FR-2] a forged or stale token does not resume a session")
        void invalidToken() {
            auth.register("ash", "pikachu1");
            device.save("forged-token");
            assertNull(reopen().resumeSession());
            assertTrue(device.load().isEmpty(), "v3: an unknown token clears the device file");
        }

        @Test
        @Tag("NFR-2")
        @DisplayName("[FR-2][NFR-2] the database keeps only a SHA-256 hash of the token, mapped to the user")
        void databaseStoresOnlyHash() {
            User u = auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            String token = device.load().orElseThrow();
            assertEquals(1, tokens.userIdByHash.size());
            String storedHash = tokens.userIdByHash.keySet().iterator().next();
            assertNotEquals(token, storedHash);
            assertEquals(sessionTokens.hash(token), storedHash);
            assertEquals(u.getUserId(), tokens.userIdByHash.get(storedHash));
        }

        @Test
        @Tag("NFR-2")
        @DisplayName("[FR-2][NFR-2] a copied database alone cannot log in: the stored hash is not a valid token")
        void hashIsNotAToken() {
            auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            String storedHash = tokens.userIdByHash.keySet().iterator().next();
            device.save(storedHash);
            assertNull(reopen().resumeSession());
        }

        @Test
        @DisplayName("[FR-2] resuming looks the user up by id from the token row, so a renamed or reloaded user still resumes")
        void resumeLooksUpUserById() {
            User u = auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            users.save(new User(u.getUserId(), "ash-renamed", u.getPasswordHash(), u.getRole()));
            Session s = reopen().resumeSession();
            assertNotNull(s);
            assertEquals("ash-renamed", s.getUser().getUsername());
        }

        @Test
        @DisplayName("[FR-2] a token whose user no longer exists does not resume a session")
        void tokenForDeletedUser() {
            User u = auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            users.byId.remove(u.getUserId());
            assertNull(reopen().resumeSession());
        }

        @Test
        @DisplayName("[FR-2] each remembered login gets a different token")
        void tokensUnique() {
            auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            String first = device.load().orElseThrow();
            auth.logout();
            auth.login("ash", "pikachu1", true);
            assertNotEquals(first, device.load().orElseThrow());
        }
    }

    @Nested
    @Tag("FR-3")
    @DisplayName("FR-3: logout")
    class Logout {
        @Test
        @Tag("A-3")
        @DisplayName("[FR-3][A-3] logging out deletes the device token")
        void logoutClearsDevice() {
            auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            auth.logout();
            assertTrue(device.load().isEmpty());
        }

        @Test
        @DisplayName("[FR-3] after logout, reopening the app shows the login screen")
        void logoutEndsRemembered() {
            auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            auth.logout();
            assertNull(reopen().resumeSession());
        }

        @Test
        @DisplayName("[FR-3] the old token is revoked, so a copied token stops working")
        void tokenRevoked() {
            auth.register("ash", "pikachu1");
            auth.login("ash", "pikachu1", true);
            String token = device.load().orElseThrow();
            auth.logout();
            assertTrue(tokens.userIdByHash.isEmpty(), "logout deletes the session_tokens row");
            device.save(token); // someone restores the old file
            assertNull(reopen().resumeSession());
        }

        @Test
        @DisplayName("[FR-3] logout without a session does not fail")
        void logoutWithoutSession() {
            assertDoesNotThrow(auth::logout);
        }
    }
}
