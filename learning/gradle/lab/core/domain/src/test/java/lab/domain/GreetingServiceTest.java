package lab.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GreetingServiceTest {
    private final GreetingService service = new GreetingService();

    @Test
    void trimsNameBeforeGreeting() {
        assertEquals("Hello, Gradle!", service.greet("  Gradle  "));
    }

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () -> service.greet("  "));
    }
}
