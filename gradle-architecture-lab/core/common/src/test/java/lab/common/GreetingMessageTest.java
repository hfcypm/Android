package lab.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class GreetingMessageTest {
    @Test
    public void createsGreetingForName() {
        GreetingMessage greeting = new GreetingMessage();

        assertEquals("Hello, Gradle!", greeting.create("Gradle"));
    }
}
