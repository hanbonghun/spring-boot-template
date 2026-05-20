package com.example.app.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.app.user.events.UserRegisteredEvent;
import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;
import com.example.domain.user.port.UserRepository;

@Service
class UserService implements UserFacade {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final ApplicationEventPublisher events;

    UserService(UserRepository users, ApplicationEventPublisher events) {
        this.users = users;
        this.events = events;
    }

    @Override
    @Transactional
    public User register(Email email, String displayName) {
        User saved = users.save(User.register(email, displayName));
        log.atInfo()
                .addKeyValue("userId", saved.id().value())
                .addKeyValue("email", saved.email().value())
                .log("user registered");
        events.publishEvent(new UserRegisteredEvent(saved.id().value(), saved.email().value()));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public User get(UserId id) {
        return users.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }
}
