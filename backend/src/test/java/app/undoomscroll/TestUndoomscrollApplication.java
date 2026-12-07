package app.undoomscroll;

import org.springframework.boot.SpringApplication;

public class TestUndoomscrollApplication {

    public static void main(String[] args) {
        SpringApplication.from(UndoomscrollApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
