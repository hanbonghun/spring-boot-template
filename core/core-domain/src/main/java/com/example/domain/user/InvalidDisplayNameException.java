package com.example.domain.user;

import com.example.domain.shared.DomainException;

public class InvalidDisplayNameException extends DomainException {

    public InvalidDisplayNameException() {
        super("USER_INVALID_DISPLAY_NAME", "Display name must not be blank");
    }
}
