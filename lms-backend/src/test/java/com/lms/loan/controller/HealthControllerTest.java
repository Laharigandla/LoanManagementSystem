package com.lms.loan.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthControllerTest {

    @Test
    void healthShouldReturnAppIsUp() {
        HealthController controller = new HealthController();
        assertEquals("APP IS UP", controller.health());
    }
}
