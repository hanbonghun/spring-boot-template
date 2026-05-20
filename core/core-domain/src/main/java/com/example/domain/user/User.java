package com.example.domain.user;

import java.time.Instant;
import java.util.Objects;

public final class User {

    private final UserId id;
    private final Email email;
    private String displayName;
    private final Instant createdAt;

    private User(UserId id, Email email, String displayName, Instant createdAt) {
        this.id = Objects.requireNonNull(id);
        this.email = Objects.requireNonNull(email);
        this.displayName = Objects.requireNonNull(displayName);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public static User register(Email email, String displayName) {
        return new User(UserId.newId(), email, displayName, Instant.now());
    }

    public static User rehydrate(UserId id, Email email, String displayName, Instant createdAt) {
        return new User(id, email, displayName, createdAt);
    }

    public void rename(String newDisplayName) {
        if (newDisplayName == null || newDisplayName.isBlank()) {
            throw new InvalidDisplayNameException();
        }
        this.displayName = newDisplayName;
    }

    public UserId id() { return id; }
    public Email email() { return email; }
    public String displayName() { return displayName; }
    public Instant createdAt() { return createdAt; }
}
