package app.undoomscroll.auth;

import app.undoomscroll.auth.TokenService.AuthToken;
import app.undoomscroll.user.User;
import app.undoomscroll.user.UserRepository;
import java.time.Clock;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.clock = clock;
    }

    @Transactional
    public AuthToken register(String email, String password) {
        String normalized = User.normalizeEmail(email);
        if (users.existsByEmail(normalized)) {
            throw new EmailAlreadyUsedException();
        }
        User user = users.save(new User(normalized, passwordEncoder.encode(password), clock.instant()));
        return tokens.issue(user);
    }

    @Transactional(readOnly = true)
    public AuthToken login(String email, String password) {
        return users.findByEmail(User.normalizeEmail(email))
                .filter(user -> passwordEncoder.matches(password, user.getPasswordHash()))
                .map(tokens::issue)
                .orElseThrow(InvalidCredentialsException::new);
    }

    public static class EmailAlreadyUsedException extends RuntimeException {
        EmailAlreadyUsedException() {
            super("An account with this email already exists");
        }
    }

    public static class InvalidCredentialsException extends RuntimeException {
        InvalidCredentialsException() {
            super("Wrong email or password");
        }
    }
}
