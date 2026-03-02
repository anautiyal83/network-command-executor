package com.nce.executor;

import com.nce.config.*;
import com.nce.connection.CommandTransport;
import com.nce.connection.ConnectionManager;
import com.nce.model.CommandLine;
import com.nce.report.CommandResult;
import com.nce.report.PhaseReport;
import com.nce.validation.ValidationEngine;
import org.junit.Test;

import java.util.*;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Tests for forEach dynamic expansion and dependent variable substitution.
 */
public class CommandExecutorForEachTest {

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private NCEConfig configWithForEach(String actionName, int forEachIndex,
                                        String sourceVar, String itemVar) {
        NCEConfig config = new NCEConfig();

        NetworkElementConfig ne = new NetworkElementConfig();
        ne.setId("bastion");
        ne.setHost("10.0.0.1");
        ne.setProtocol("ssh");
        ne.setUsername("user");
        config.setNetworkElements(Collections.singletonList(ne));

        ForEachConfig fe = new ForEachConfig();
        fe.setSourceVar(sourceVar);
        fe.setItemVar(itemVar);

        CommandConfig forEachCmd = new CommandConfig();
        forEachCmd.setIndex(forEachIndex);
        forEachCmd.setDescription("Template command");
        forEachCmd.setForEach(fe);

        Map<String, List<CommandConfig>> commands = new LinkedHashMap<>();
        commands.put(actionName, Collections.singletonList(forEachCmd));
        config.setCommands(commands);

        config.setTimeouts(new TimeoutConfig());
        config.setActivitySelection(new ActivitySelectionConfig());
        return config;
    }

    private CommandExecutor executorWithMockTransport(NCEConfig config) throws Exception {
        CommandTransport transport = mock(CommandTransport.class);
        when(transport.execute(anyString(), anyLong())).thenReturn("0% packet loss");

        ConnectionManager cm = mock(ConnectionManager.class);
        when(cm.getConnection(anyString())).thenReturn(transport);

        return new CommandExecutor(config, cm, new ValidationEngine());
    }

    // -------------------------------------------------------------------------
    // Test 1: forEach produces one result per item (happy path)
    // -------------------------------------------------------------------------

    @Test
    public void testForEachReturnsOneResultPerItem() throws Exception {
        NCEConfig config = configWithForEach("PING_ACTION", 0, "WORKER_IPS", "WORKER_IP");
        CommandExecutor executor = executorWithMockTransport(config);

        executor.getExtractedLists().put("WORKER_IPS",
                Arrays.asList("10.0.0.11", "10.0.0.12", "10.0.0.13"));

        CommandLine template = new CommandLine("ping -c 3 ${WORKER_IP}", 1);
        List<CommandResult> results = executor.executeExpanded(
                template, "PING_ACTION", 0, "bastion", false);

        assertEquals("forEach should return one result per item", 3, results.size());
    }

    // -------------------------------------------------------------------------
    // Test 2: each result has a distinct, substituted command string
    // -------------------------------------------------------------------------

    @Test
    public void testForEachSubstitutesItemVarInEachCommand() throws Exception {
        NCEConfig config = configWithForEach("PING_ACTION", 0, "WORKER_IPS", "WORKER_IP");
        CommandExecutor executor = executorWithMockTransport(config);

        executor.getExtractedLists().put("WORKER_IPS",
                Arrays.asList("10.0.0.11", "10.0.0.12", "10.0.0.13"));

        CommandLine template = new CommandLine("ping -c 3 ${WORKER_IP}", 1);
        List<CommandResult> results = executor.executeExpanded(
                template, "PING_ACTION", 0, "bastion", false);

        assertEquals("ping -c 3 10.0.0.11", results.get(0).getCommand());
        assertEquals("ping -c 3 10.0.0.12", results.get(1).getCommand());
        assertEquals("ping -c 3 10.0.0.13", results.get(2).getCommand());
    }

    // -------------------------------------------------------------------------
    // Test 3: all expanded results appear as separate entries in the report
    // THIS IS THE BUG TEST — was failing before the PhaseReport fix
    // -------------------------------------------------------------------------

    @Test
    public void testForEachAllResultsAppearInReport() throws Exception {
        NCEConfig config = configWithForEach("PING_ACTION", 0, "WORKER_IPS", "WORKER_IP");
        CommandExecutor executor = executorWithMockTransport(config);

        executor.getExtractedLists().put("WORKER_IPS",
                Arrays.asList("10.0.0.11", "10.0.0.12", "10.0.0.13"));

        CommandLine template = new CommandLine("ping -c 3 ${WORKER_IP}", 1);
        List<CommandResult> results = executor.executeExpanded(
                template, "PING_ACTION", 0, "bastion", false);

        PhaseReport report = new PhaseReport();
        for (CommandResult r : results) {
            report.addCommandResult(r);
        }

        assertEquals("All 3 forEach results should be in the report", 3,
                report.getCommandResults().size());
    }

    // -------------------------------------------------------------------------
    // Test 4: duplicate commands (same IP twice) — both entries must appear
    // -------------------------------------------------------------------------

    @Test
    public void testForEachDuplicateCommandsPreservedInReport() throws Exception {
        NCEConfig config = configWithForEach("PING_ACTION", 0, "WORKER_IPS", "WORKER_IP");
        CommandExecutor executor = executorWithMockTransport(config);

        // Same IP appears twice — produces duplicate command strings
        executor.getExtractedLists().put("WORKER_IPS",
                Arrays.asList("10.0.0.11", "10.0.0.11", "10.0.0.12"));

        CommandLine template = new CommandLine("ping -c 3 ${WORKER_IP}", 1);
        List<CommandResult> results = executor.executeExpanded(
                template, "PING_ACTION", 0, "bastion", false);

        PhaseReport report = new PhaseReport();
        for (CommandResult r : results) {
            report.addCommandResult(r);
        }

        // Duplicate command must NOT silently overwrite — all 3 must appear
        assertEquals("Duplicate forEach commands should both appear in report", 3,
                report.getCommandResults().size());
    }

    // -------------------------------------------------------------------------
    // Test 5: dependent variable substitution across commands
    // -------------------------------------------------------------------------

    // -------------------------------------------------------------------------
    // Test 6: dynamic validation — expression contains ${VAR} placeholder
    // -------------------------------------------------------------------------

    @Test
    public void testDynamicValidationExpressionIsSubstituted() throws Exception {
        // Build config with a command whose validation expression uses ${EXTRACTED_IP}
        NCEConfig config = new NCEConfig();
        NetworkElementConfig ne = new NetworkElementConfig();
        ne.setId("bastion");
        ne.setHost("10.0.0.1");
        ne.setProtocol("ssh");
        ne.setUsername("user");
        config.setNetworkElements(Collections.singletonList(ne));
        config.setTimeouts(new TimeoutConfig());
        config.setActivitySelection(new ActivitySelectionConfig());

        ValidationConfig valConfig = new ValidationConfig();
        valConfig.setEnabled(true);
        valConfig.setType("contains");
        valConfig.setExpression("${EXTRACTED_IP}");   // dynamic — resolved at runtime
        valConfig.setCriteria("IP ${EXTRACTED_IP} should be present in routing table");
        valConfig.setSuccessMessage("IP ${EXTRACTED_IP} is present.");
        valConfig.setFailureMessage("IP ${EXTRACTED_IP} is missing.");

        CommandConfig cmdConfig = new CommandConfig();
        cmdConfig.setIndex(0);
        cmdConfig.setDescription("Check route for extracted IP");
        cmdConfig.setValidation(valConfig);

        Map<String, List<CommandConfig>> commands = new LinkedHashMap<>();
        commands.put("ROUTE_CHECK", Collections.singletonList(cmdConfig));
        config.setCommands(commands);

        // Mock transport returns output that contains the IP
        CommandTransport transport = mock(CommandTransport.class);
        when(transport.execute(anyString(), anyLong()))
                .thenReturn("2401:4900:40:3::45d via 2401:4900:d0:46a6::1 dev eth0");

        ConnectionManager cm = mock(ConnectionManager.class);
        when(cm.getConnection(anyString())).thenReturn(transport);

        CommandExecutor executor = new CommandExecutor(config, cm, new ValidationEngine());

        // Simulate previous command having extracted the IP
        executor.getExtractedValues().put("EXTRACTED_IP", "2401:4900:40:3::45d");

        CommandLine cmd = new CommandLine("ip -6 route show", 1);
        List<CommandResult> results = executor.executeExpanded(
                cmd, "ROUTE_CHECK", 0, "bastion", false);

        assertEquals(1, results.size());
        CommandResult result = results.get(0);

        // Validation should PASS — output contains the substituted IP
        assertEquals("success", result.getCommandDetail().getValidationStatus());

        // Messages in the report should also have the substituted IP
        assertEquals("IP 2401:4900:40:3::45d is present.",
                result.getCommandDetail().getValidationConclusion());
    }

    // -------------------------------------------------------------------------
    // Test 7: block forEach — a group of commands runs for each item
    // -------------------------------------------------------------------------

    @Test
    public void testForEachBlockExecutesAllCommandsPerItem() throws Exception {
        // Config: 3 commands; cmd0 has forEach with commandCount=3
        NCEConfig config = new NCEConfig();
        NetworkElementConfig ne = new NetworkElementConfig();
        ne.setId("bastion");
        ne.setHost("10.0.0.1");
        ne.setProtocol("ssh");
        ne.setUsername("user");
        config.setNetworkElements(Collections.singletonList(ne));
        config.setTimeouts(new TimeoutConfig());
        config.setActivitySelection(new ActivitySelectionConfig());

        ForEachConfig fe = new ForEachConfig();
        fe.setSourceVar("WORKER_NODES");
        fe.setItemVar("WORKER");
        fe.setCommandCount(3);

        CommandConfig cmd0 = new CommandConfig();
        cmd0.setIndex(0);
        cmd0.setDescription("Login to ${WORKER}");
        cmd0.setForEach(fe);

        CommandConfig cmd1 = new CommandConfig();
        cmd1.setIndex(1);
        cmd1.setDescription("Chroot on ${WORKER}");

        CommandConfig cmd2 = new CommandConfig();
        cmd2.setIndex(2);
        cmd2.setDescription("Check route on ${WORKER}");

        Map<String, List<CommandConfig>> commands = new LinkedHashMap<>();
        commands.put("WORKER_ACTION", Arrays.asList(cmd0, cmd1, cmd2));
        config.setCommands(commands);

        // Transport returns different outputs to distinguish commands
        CommandTransport transport = mock(CommandTransport.class);
        when(transport.execute(eq("oc debug node/wrk01"), anyLong())).thenReturn("To use host binaries wrk01");
        when(transport.execute(eq("chroot /host"), anyLong())).thenReturn("sh-4.4#");
        when(transport.execute(eq("ip route show"), anyLong())).thenReturn("default via 10.0.0.1");
        when(transport.execute(eq("oc debug node/wrk02"), anyLong())).thenReturn("To use host binaries wrk02");

        ConnectionManager cm = mock(ConnectionManager.class);
        when(cm.getConnection(anyString())).thenReturn(transport);

        CommandExecutor executor = new CommandExecutor(config, cm, new ValidationEngine());
        executor.getExtractedLists().put("WORKER_NODES", Arrays.asList("wrk01", "wrk02"));

        List<CommandLine> block = Arrays.asList(
                new CommandLine("oc debug node/${WORKER}", 1),
                new CommandLine("chroot /host", 1),
                new CommandLine("ip route show", 1)
        );

        List<CommandResult> results = executor.executeExpandedBlock(
                block, "WORKER_ACTION", 0, "bastion", false);

        // 2 workers × 3 commands = 6 results
        assertEquals("Block forEach should produce itemCount x blockSize results", 6, results.size());

        // Verify execution order: wrk01 block first, then wrk02 block
        assertEquals("oc debug node/wrk01", results.get(0).getCommand());
        assertEquals("chroot /host",         results.get(1).getCommand());
        assertEquals("ip route show",         results.get(2).getCommand());
        assertEquals("oc debug node/wrk02", results.get(3).getCommand());
        assertEquals("chroot /host",         results.get(4).getCommand());
        assertEquals("ip route show",         results.get(5).getCommand());
    }

    // -------------------------------------------------------------------------
    // Test 8: block forEach dry-run — produces one skipped result per cmd per item slot
    // -------------------------------------------------------------------------

    @Test
    public void testForEachBlockDryRunProducesOneResultPerBlockCommand() throws Exception {
        NCEConfig config = new NCEConfig();
        NetworkElementConfig ne = new NetworkElementConfig();
        ne.setId("bastion");
        ne.setHost("10.0.0.1");
        ne.setProtocol("ssh");
        ne.setUsername("user");
        config.setNetworkElements(Collections.singletonList(ne));
        config.setTimeouts(new TimeoutConfig());
        config.setActivitySelection(new ActivitySelectionConfig());

        ForEachConfig fe = new ForEachConfig();
        fe.setSourceVar("WORKER_NODES");
        fe.setItemVar("WORKER");
        fe.setCommandCount(2);

        CommandConfig cmd0 = new CommandConfig();
        cmd0.setIndex(0);
        cmd0.setDescription("Login to ${WORKER}");
        cmd0.setForEach(fe);

        CommandConfig cmd1 = new CommandConfig();
        cmd1.setIndex(1);
        cmd1.setDescription("Chroot on ${WORKER}");

        Map<String, List<CommandConfig>> commands = new LinkedHashMap<>();
        commands.put("WORKER_ACTION", Arrays.asList(cmd0, cmd1));
        config.setCommands(commands);

        CommandExecutor executor = executorWithMockTransport(config);

        List<CommandLine> block = Arrays.asList(
                new CommandLine("oc debug node/${WORKER}", 1),
                new CommandLine("chroot /host", 1)
        );

        List<CommandResult> results = executor.executeExpandedBlock(
                block, "WORKER_ACTION", 0, "bastion", true /* dryRun */);

        // Dry-run with block of 2 → 2 placeholder results (one per block command)
        assertEquals("Dry-run block forEach should return one result per block command", 2, results.size());
    }

    @Test
    public void testDependentVariableSubstitution() throws Exception {
        NCEConfig config = new NCEConfig();
        NetworkElementConfig ne = new NetworkElementConfig();
        ne.setId("bastion");
        ne.setHost("10.0.0.1");
        ne.setProtocol("ssh");
        ne.setUsername("user");
        config.setNetworkElements(Collections.singletonList(ne));
        config.setTimeouts(new TimeoutConfig());
        config.setActivitySelection(new ActivitySelectionConfig());
        config.setCommands(new LinkedHashMap<>());

        CommandExecutor executor = executorWithMockTransport(config);

        // Simulate cmd 0 having extracted POD_NAME
        executor.getExtractedValues().put("POD_NAME", "my-pod-abc123");

        // cmd 1 uses ${POD_NAME} from cmd 0
        CommandLine cmd = new CommandLine("oc exec ${POD_NAME} -n udm -- ping -c 3 192.168.1.1", 1);
        List<CommandResult> results = executor.executeExpanded(
                cmd, "SOME_ACTION", 0, "bastion", false);

        assertEquals(1, results.size());
        assertEquals("oc exec my-pod-abc123 -n udm -- ping -c 3 192.168.1.1",
                results.get(0).getCommand());
    }
}
