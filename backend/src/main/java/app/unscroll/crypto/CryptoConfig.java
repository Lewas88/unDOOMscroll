package app.unscroll.crypto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CryptoConfig {

    @Bean
    SecretCipher secretCipher(@Value("${unscroll.encryption-key:}") String key) {
        return new SecretCipher(key);
    }
}
