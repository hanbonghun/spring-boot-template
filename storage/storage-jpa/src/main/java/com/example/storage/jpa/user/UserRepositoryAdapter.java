package com.example.storage.jpa.user;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.example.domain.user.User;
import com.example.domain.user.UserId;
import com.example.domain.user.port.UserRepository;

@Repository
class UserRepositoryAdapter implements UserRepository {

    private final UserJpaRepository delegate;

    UserRepositoryAdapter(UserJpaRepository delegate) {
        this.delegate = delegate;
    }

    @Override
    public User save(User user) {
        UserEntity saved = delegate.save(UserEntity.fromDomain(user));
        return saved.toDomain();
    }

    @Override
    public Optional<User> findById(UserId id) {
        return delegate.findById(id.value()).map(UserEntity::toDomain);
    }
}
