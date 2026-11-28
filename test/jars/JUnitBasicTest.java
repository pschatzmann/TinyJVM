import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;

// JUnit 4: the basic assertions and runner, on a test class of its own (one test fails on purpose).
public class JUnitBasicTest {
    public static class Basic {
        @Test
        public void additionWorks() {
            assertEquals(4, 2 + 2);
        }

        @Test
        public void listsGrow() {
            List<String> list = new ArrayList<String>();
            list.add("a");
            assertEquals(1, list.size());
            assertTrue(list.contains("a"));
        }

        @Test
        public void stringsAndNulls() {
            assertNull(null);
            assertNotNull("x");
            assertEquals("HELLO", "hello".toUpperCase());
        }

        @Test(expected = ArithmeticException.class)
        public void divisionByZeroThrows() {
            int z = 0;
            int r = 5 / z;
        }

        @Test
        public void failsOnPurpose() {
            assertEquals("expected text", "actual text");
        }

        @Test
        public void floatingPoint() {
            assertEquals(0.3, 0.1 + 0.2, 1e-9);
        }
    }

    public static void main(String[] args) {
        Result result = JUnitCore.runClasses(Basic.class);
        System.out.println("run " + result.getRunCount() + " failed " + result.getFailureCount()
                + " ignored " + result.getIgnoreCount());
        for (Failure f : result.getFailures()) {
            System.out.println("failure " + f.getTestHeader() + ": " + f.getMessage());
        }
        System.out.println("success " + result.wasSuccessful());
    }
}
