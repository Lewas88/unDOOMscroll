package app.unscroll;

import org.springframework.boot.SpringApplication;

public class TestUnscrollApplication {

    public static void main(String[] args) {
        SpringApplication.from(UnscrollApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
