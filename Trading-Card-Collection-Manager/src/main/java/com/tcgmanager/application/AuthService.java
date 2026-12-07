package com.tcgmanager.application;

import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;
import com.tcgmanager.infrastructure.DeviceSessionStore;
import com.tcgmanager.infrastructure.SessionTokenRepository;
import com.tcgmanager.infrastructure.UserRepository;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Login, registration, remembered device sessions and logout (FR-1 to FR-4, A-2, A-3, NFR-2).
 * The device file holds only the raw session token; the session_tokens table holds only its
 * hash, mapped to the user.
 */
public class AuthService {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.-]{3,32}");
    public static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final DeviceSessionStore deviceStore;
    private final SessionTokenRepository tokenRepository;
    private final SessionTokens tokens;
    private final SecureRandom random = new SecureRandom();
    private Session current;

    public AuthService(UserRepository users, PasswordHasher hasher, DeviceSessionStore deviceStore,
                       SessionTokenRepository tokenRepository, SessionTokens tokens) {
        this.users = users;
        this.hasher = hasher;
        this.deviceStore = deviceStore;
        this.tokenRepository = tokenRepository;
        this.tokens = tokens;
    }

    /** FR-4: registration always creates a COLLECTOR account. */
    public User register(String username, String password) {
        String name = username == null ? "" : username.trim();
        if (!USERNAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Username must be 3-32 letters, digits, '.', '_' or '-'");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (users.findByUsername(name) != null) {
            throw new IllegalArgumentException("Username '" + name + "' is already taken");
        }
        User user = new User(UUID.randomUUID().toString(), name, hasher.hash(password), Role.COLLECTOR);
        users.save(user);
        return user;
    }

    /**
     * FR-1 / FR-2: checks the credentials; with remember=true this device keeps a session token.
     * Throws SecurityException for a wrong username or password.
     */
    public Session login(String username, String password, boolean remember) {
        User user = username == null ? null : users.findByUsername(username.trim());
        if (user == null || !hasher.verify(password, user.getPasswordHash())) {
            throw new SecurityException("Invalid username or password");
        }
        forgetDevice();
        if (remember) {
            String token = tokens.generate();
            tokenRepository.save(tokens.hash(token), user.getUserId());
            deviceStore.save(token);
        }
        current = new Session(user);
        return current;
    }

    /**
     * FR-2: at launch, the remembered session for this device, or null to show the login
     * screen. An unknown token is cleared from the device.
     */
    public Session resumeSession() {
        Optional<String> token = deviceStore.load();
        if (token.isEmpty()) return null;
        Optional<String> userId = tokenRepository.findUserId(tokens.hash(token.get()));
        User user = userId.map(users::findById).orElse(null);
        if (user == null) {
            deviceStore.clear();
            return null;
        }
        current = new Session(user);
        return current;
    }

    /** FR-3: ends the session and deletes the remembered token from the database and the device. */
    public void logout() {
        forgetDevice();
        current = null;
    }

    public Session getCurrentSession() { return current; }

    /**
     * A-2: creates the maintainer account on first boot. Returns true if it was created,
     * false if that username already exists.
     */
    public boolean ensureMaintainerSeeded(String username, String password) {
        if (users.findByUsername(username) != null) return false;
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        users.save(new User(UUID.randomUUID().toString(), username, hasher.hash(password), Role.MAINTAINER));
        return true;
    }

    /** A random password, for scripted setups. */
    public String generatePassword() {
        byte[] b = new byte[12];
        random.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private void forgetDevice() {
        deviceStore.load().ifPresent(t -> tokenRepository.delete(tokens.hash(t)));
        deviceStore.clear();
    }
}
