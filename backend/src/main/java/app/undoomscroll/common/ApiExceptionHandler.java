package app.undoomscroll.common;

import app.undoomscroll.auth.AuthService.EmailAlreadyUsedException;
import app.undoomscroll.auth.AuthService.InvalidCredentialsException;
import app.undoomscroll.blocking.DnsBlockerException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns domain and validation errors into RFC 9457 problem details. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        exception
                .getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Some fields are not valid");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(EmailAlreadyUsedException.class)
    ProblemDetail emailAlreadyUsed(EmailAlreadyUsedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setProperty("errors", Map.of("email", exception.getMessage()));
        return problem;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail invalidCredentials(InvalidCredentialsException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(DnsBlockerException.InvalidCredentials.class)
    ProblemDetail dnsInvalidCredentials() {
        return fieldProblem("apiKey", "NextDNS rejected this API key");
    }

    @ExceptionHandler(DnsBlockerException.ProfileNotFound.class)
    ProblemDetail dnsProfileNotFound() {
        return fieldProblem("profileId", "NextDNS has no profile with this ID for this API key");
    }

    @ExceptionHandler(DnsBlockerException.RateLimited.class)
    ProblemDetail dnsRateLimited() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.TOO_MANY_REQUESTS, "NextDNS is receiving too many requests. Try again in a minute.");
    }

    @ExceptionHandler(DnsBlockerException.class)
    ProblemDetail dnsUnavailable() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY, "NextDNS could not be reached. Try again in a moment.");
    }

    private static ProblemDetail fieldProblem(String field, String message) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, message);
        problem.setProperty("errors", Map.of(field, message));
        return problem;
    }
}
