package com.example.aiproject;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ArchitectureSmokeTest {

    @Test
    void applicationContextLoads() {
        assertThat(BackendApplication.class.getPackageName())
                .isEqualTo("com.example.aiproject");
    }
}
