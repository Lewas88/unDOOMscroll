package app.undoomscroll.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.undoomscroll.crypto.SecretCipher.SecretCipherException;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class SecretCipherTests {

    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String OTHER_KEY =
            Base64.getEncoder().encodeToString("x".repeat(32).getBytes());

    private final SecretCipher cipher = new SecretCipher(KEY);

    @Test
    void decryptsWhatItEncrypted() {
        String encrypted = cipher.encrypt("my-api-key", "user-1");

        assertThat(cipher.decrypt(encrypted, "user-1")).isEqualTo("my-api-key");
    }

    @Test
    void neverStoresThePlainValue() {
        String encrypted = cipher.encrypt("my-api-key", "user-1");

        assertThat(encrypted).doesNotContain("my-api-key");
        assertThat(new String(Base64.getDecoder().decode(encrypted))).doesNotContain("my-api-key");
    }

    @Test
    void usesAFreshIvEveryTime() {
        assertThat(cipher.encrypt("same", "user-1")).isNotEqualTo(cipher.encrypt("same", "user-1"));
    }

    @Test
    void failsWithAnotherKey() {
        String encrypted = cipher.encrypt("my-api-key", "user-1");

        assertThatThrownBy(() -> new SecretCipher(OTHER_KEY).decrypt(encrypted, "user-1"))
                .isInstanceOf(SecretCipherException.class);
    }

    @Test
    void failsInAnotherContext() {
        String encrypted = cipher.encrypt("my-api-key", "user-1");

        assertThatThrownBy(() -> cipher.decrypt(encrypted, "user-2")).isInstanceOf(SecretCipherException.class);
    }

    @Test
    void detectsTampering() {
        byte[] bytes = Base64.getDecoder().decode(cipher.encrypt("my-api-key", "user-1"));
        bytes[bytes.length - 1] ^= 1;

        assertThatThrownBy(() -> cipher.decrypt(Base64.getEncoder().encodeToString(bytes), "user-1"))
                .isInstanceOf(SecretCipherException.class);
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> cipher.decrypt("not base64!", "user-1")).isInstanceOf(SecretCipherException.class);
        assertThatThrownBy(() -> cipher.decrypt("AAAA", "user-1")).isInstanceOf(SecretCipherException.class);
    }

    @Test
    void requiresA256BitKey() {
        assertThatThrownBy(() -> new SecretCipher(null)).hasMessageContaining("must be set");
        assertThatThrownBy(() -> new SecretCipher(Base64.getEncoder().encodeToString(new byte[16])))
                .hasMessageContaining("256 bits");
    }
}
