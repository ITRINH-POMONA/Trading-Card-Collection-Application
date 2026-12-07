package com.tcgmanager.infrastructure;

import java.util.Optional;

/** The remembered-login token kept on this device (A-3). Only the raw token, never a password. */
public interface DeviceSessionStore {
    void save(String token);
    Optional<String> load();
    void clear();
}
