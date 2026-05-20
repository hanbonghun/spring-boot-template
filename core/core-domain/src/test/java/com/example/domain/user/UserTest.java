package com.example.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class UserTest {

    @Test
    void register_creates_user_with_new_id_and_now_timestamp() {
        User user = User.register(new Email("foo@bar.com"), "Foo");

        assertThat(user.id()).isNotNull();
        assertThat(user.email().value()).isEqualTo("foo@bar.com");
        assertThat(user.createdAt()).isNotNull();
    }

    @Test
    void rename_with_blank_throws() {
        User user = User.register(new Email("foo@bar.com"), "Foo");
        assertThatThrownBy(() -> user.rename(" ")).isInstanceOf(InvalidDisplayNameException.class);
    }

    @Test
    void invalid_email_throws() {
        assertThatThrownBy(() -> new Email("not-an-email")).isInstanceOf(InvalidEmailException.class);
    }
}
