import static org.hamcrest.CoreMatchers.*;
import static org.junit.Assert.*;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.junit.Assume;
import org.junit.Before;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.AfterClass;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

// JUnit 4 features on the VM: fixtures, rules, assertThrows, assumptions, ignore, timeouts, Hamcrest and Parameterized.
// The listener prints one line per test event, so the output is the same on the reference JDK.
public class JUnitFeaturesRun {
    public static class Features {
    static int classSetups;
    int setups;

    @BeforeClass
    public static void beforeAll() {
        classSetups++;
    }

    @AfterClass
    public static void afterAll() {
        assertEquals(1, classSetups);
    }

    @Before
    public void setUp() {
        setups++;
    }

    @After
    public void tearDown() {
        assertEquals(1, setups);
    }

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void temporaryFileIsWritten() throws Exception {
        File file = folder.newFile("note.txt");
        FileWriter w = new FileWriter(file);
        w.write("hello junit");
        w.close();
        assertEquals("hello junit", readAll(file));
    }

    private static String readAll(File f) throws Exception {
        java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f));
        String line = r.readLine();
        r.close();
        return line;
    }

    @Test
    public void exceptionsAreAsserted() {
        Exception e = assertThrows(IllegalStateException.class, new org.junit.function.ThrowingRunnable() {
            public void run() {
                throw new IllegalStateException("bad state");
            }
        });
        assertEquals("bad state", e.getMessage());
    }

    @Test
    public void hamcrestMatchers() {
        List<String> names = Arrays.asList("ann", "bob");
        assertThat(names, hasItem("bob"));
        assertThat(names, not(hasItem("zed")));
        assertThat("junit", containsString("nit"));
    }

    @Test
    public void assumptionSkipsTheTest() {
        Assume.assumeTrue(false);
        fail("not reached");
    }

    @Ignore("not run on purpose")
    @Test
    public void ignoredTest() {
        fail("must not run");
    }

    @Test(timeout = 5000)
    public void runsWithinTheTimeout() throws Exception {
        Thread.sleep(10);
        assertTrue(true);
    }

    @RunWith(Parameterized.class)
    public static class Squares {
        private final int input;
        private final int expected;

        public Squares(int input, int expected) {
            this.input = input;
            this.expected = expected;
        }

        @Parameters(name = "{0}^2")
        public static Collection<Object[]> data() {
            return Arrays.asList(new Object[][] { { 2, 4 }, { 3, 9 }, { 4, 16 } });
        }

        @Test
        public void square() {
            assertEquals(expected, input * input);
        }
    }
}

    public static void main(String[] args) throws Exception {
        org.junit.runner.JUnitCore core = new org.junit.runner.JUnitCore();
        core.addListener(new org.junit.runner.notification.RunListener() {
            public void testStarted(org.junit.runner.Description d) { System.out.println("start " + d.getDisplayName()); }
            public void testFinished(org.junit.runner.Description d) { System.out.println("finish " + d.getDisplayName()); }
            public void testFailure(org.junit.runner.notification.Failure f) { System.out.println("FAIL " + f.getDescription().getDisplayName() + ": " + f.getMessage()); }
            public void testIgnored(org.junit.runner.Description d) { System.out.println("ignored " + d.getDisplayName()); }
            public void testAssumptionFailure(org.junit.runner.notification.Failure f) { System.out.println("assumption " + f.getDescription().getDisplayName()); }
        });
        org.junit.runner.Result r = core.run(Features.class, Features.Squares.class);
        System.out.println("run " + r.getRunCount() + " failed " + r.getFailureCount() + " ignored " + r.getIgnoreCount()
                + " assumptions " + r.getAssumptionFailureCount());
    }
}
