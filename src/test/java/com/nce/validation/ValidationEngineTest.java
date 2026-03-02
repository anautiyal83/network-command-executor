package com.nce.validation;

import com.nce.config.ValidationConfig;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class ValidationEngineTest {

    private ValidationEngine engine;

    @Before
    public void setUp() {
        engine = new ValidationEngine();
    }

    @Test
    public void testContainsValidation_pass() {
        ValidationConfig config = createConfig("contains", "Running", false, "Pods should be running");
        String output = "pod-abc   1/1     Running   0     3d\npod-def   1/1     Running   0     3d";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
        assertTrue(result.getConclusion().contains("PASSED"));
    }

    @Test
    public void testContainsValidation_fail() {
        ValidationConfig config = createConfig("contains", "Running", false, "Pods should be running");
        String output = "pod-abc   0/1     CrashLoopBackOff   5     3d";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.failed, result.getStatus());
        assertTrue(result.getConclusion().contains("FAILED"));
    }

    @Test
    public void testContainsNegated_pass() {
        ValidationConfig config = createConfig("contains", "Error", true, "No errors expected");
        String output = "Configuration committed successfully";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
    }

    @Test
    public void testContainsNegated_fail() {
        ValidationConfig config = createConfig("contains", "Error", true, "No errors expected");
        String output = "Error: invalid configuration entry";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.failed, result.getStatus());
    }

    @Test
    public void testRegexValidation_pass() {
        ValidationConfig config = createConfig("regex", "\"pid\":\\s*\\d+", false, "Process ID should be found");
        String output = "\"pid\": 51424\n\"path\": \"/proc/47275/ns/pid\"";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
    }

    @Test
    public void testRegexValidation_negatedPass() {
        // Any output = unhealthy pods found. PASS if no output matches.
        ValidationConfig config = createConfig("regex", ".+", true, "No pods in bad state");
        String output = "";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
    }

    @Test
    public void testRegexValidation_negatedFail() {
        ValidationConfig config = createConfig("regex", ".+", true, "No pods in bad state");
        String output = "pod-xyz   0/1   CrashLoopBackOff";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.failed, result.getStatus());
    }

    @Test
    public void testExactMatchValidation_pass() {
        ValidationConfig config = createConfig("exact", "Commit complete", false, "Commit succeeded");
        String output = "  Commit complete  ";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
    }

    @Test
    public void testExactMatchValidation_fail() {
        ValidationConfig config = createConfig("exact", "Commit complete", false, "Commit succeeded");
        String output = "Commit complete.\nConfiguration saved.";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.failed, result.getStatus());
    }

    @Test
    public void testSkippedWhenDisabled() {
        ValidationConfig config = new ValidationConfig();
        config.setEnabled(false);

        ValidationResult result = engine.validate("some output", config);

        assertEquals(ValidationResult.Status.skipped, result.getStatus());
    }

    @Test
    public void testSkippedWhenNull() {
        ValidationResult result = engine.validate("some output", null);
        assertEquals(ValidationResult.Status.skipped, result.getStatus());
    }

    @Test
    public void testContainsWithPacketLoss() {
        ValidationConfig config = createConfig("contains", "0% packet loss", false, "Gateway should be reachable");
        String output = "64 bytes from 10.0.1.1: icmp_seq=1 ttl=64 time=0.5ms\n--- ping statistics ---\n5 packets transmitted, 5 received, 0% packet loss";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
    }

    @Test
    public void testContainsConnected() {
        ValidationConfig config = createConfig("contains", "Connected", false, "NRF service should be reachable");
        String output = "* Connected to [fd00::1]:8080 (fd00::1) port 8080 (#0)";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
    }

    @Test
    public void testContainsCommitComplete() {
        ValidationConfig config = createConfig("contains", "Commit complete", false, "Configuration commit should succeed");
        String output = "admin@oam-node(config)# commit\nCommit complete.\nadmin@oam-node(config)#";

        ValidationResult result = engine.validate(output, config);

        assertEquals(ValidationResult.Status.success, result.getStatus());
    }

    private ValidationConfig createConfig(String type, String expression, boolean negate, String criteria) {
        ValidationConfig config = new ValidationConfig();
        config.setEnabled(true);
        config.setType(type);
        config.setExpression(expression);
        config.setNegate(negate);
        config.setCriteria(criteria);
        return config;
    }
}
