package com.nce.orchestrator;

import com.nce.model.*;
import com.nce.parser.MopParser;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Tests for MOP parsing integration and activity selection logic.
 */
public class MopOrchestratorTest {

    private final MopParser parser = new MopParser();

    @Test
    public void testParsePrecheckActivities() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_HEALTH_PRECHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=HEALTH_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "oc get pods -n ns1",
                "}",
                "",
                "##ACTIVITY_ROUTE_PRECHECK",
                "## OPTIONAL",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_2=ROUTE_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_2=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_2={",
                "oc get net-attach-def name -n ns1",
                "$Block1",
                "oc get network-attachment-definition -o json",
                "$Block1",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        List<Activity> prechecks = doc.getActivitiesByCategory(ActivityCategory.PRECHECK);
        assertEquals(2, prechecks.size());

        // First precheck
        assertFalse(prechecks.get(0).isOptional());
        assertEquals(1, prechecks.get(0).getActions().get(0).getCommands().size());

        // Second precheck is optional and has Block markers filtered out
        assertTrue(prechecks.get(1).isOptional());
        assertEquals(2, prechecks.get(1).getActions().get(0).getCommands().size());
    }

    @Test
    public void testParseExecutionActivities() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_NAD_EXECUTION",
                "## OPTIONAL",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=NAD_EXECUTION",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "$Block1",
                "oc apply -f config.yaml",
                "$Block1",
                "}",
                "",
                "##ACTIVITY_REGISTRATION_EXECUTION",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_2=OAM_REGISTRATION_EXECUTION",
                "ACTIVITY_EXECUTION_METHOD_2=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_2={",
                "config t",
                "$Block1",
                "REGISTERS NIM NimConf NRFList entry1",
                "$Block1",
                "commit",
                "exit",
                "exit",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        List<Activity> executions = doc.getActivitiesByCategory(ActivityCategory.EXECUTION);
        assertEquals(2, executions.size());

        // NAD execution - optional, 1 command (Block markers skipped)
        assertTrue(executions.get(0).isOptional());
        assertEquals(1, executions.get(0).getActions().get(0).getCommands().size());

        // Registration execution - 5 commands (Block markers skipped, both exit lines kept)
        assertFalse(executions.get(1).isOptional());
        List<CommandLine> regCmds = executions.get(1).getActions().get(0).getCommands();
        assertEquals(5, regCmds.size());
        assertEquals("config t", regCmds.get(0).getCommand());
        assertEquals("REGISTERS NIM NimConf NRFList entry1", regCmds.get(1).getCommand());
        assertEquals("commit", regCmds.get(2).getCommand());
        assertEquals("exit", regCmds.get(3).getCommand());
        assertEquals("exit", regCmds.get(4).getCommand());
    }

    @Test
    public void testParseRollbackActivities() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_MY_ROLLBACK",
                "$CREATE_ROLLBACK",
                "ACTIVITY_EXECUTION_ROLLBACK_1=MY_ROLLBACK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "config t",
                "$Block1",
                "no REGISTERS NIM NimConf NRFList entry1\t#BID_REGISTRATION_EXECUTION_Block1",
                "$Block1",
                "commit",
                "exit",
                "$Block2",
                "show running-config REGISTERS NIM NimConf NRFList entry1 | nomore",
                "$Block2",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        List<Activity> rollbacks = doc.getActivitiesByCategory(ActivityCategory.ROLLBACK);
        assertEquals(1, rollbacks.size());

        Activity rollback = rollbacks.get(0);
        assertEquals(ActivityType.CREATE_ROLLBACK, rollback.getType());
        assertTrue(rollback.getActions().get(0).isRollbackAction());

        List<CommandLine> cmds = rollback.getActions().get(0).getCommands();
        assertEquals(5, cmds.size());
        assertEquals("config t", cmds.get(0).getCommand());
        // BID comment should be stripped
        assertEquals("no REGISTERS NIM NimConf NRFList entry1", cmds.get(1).getCommand());
        assertEquals("commit", cmds.get(2).getCommand());
        assertEquals("exit", cmds.get(3).getCommand());
        assertEquals("show running-config REGISTERS NIM NimConf NRFList entry1 | nomore", cmds.get(4).getCommand());
    }

    @Test
    public void testFilterByActivityType() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_CREATE_PRECHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=CREATE_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "cmd1",
                "}",
                "",
                "##ACTIVITY_MODIFY_PRECHECK",
                "$MODIFY",
                "ACTIVITY_EXECUTION_ACTION_2=MODIFY_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_2=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_2={",
                "cmd2",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        List<Activity> createActivities = doc.getActivitiesByType(ActivityType.CREATE);
        assertEquals(1, createActivities.size());
        assertEquals("CREATE_PRECHECK", createActivities.get(0).getName());

        List<Activity> modifyActivities = doc.getActivitiesByType(ActivityType.MODIFY);
        assertEquals(1, modifyActivities.size());
        assertEquals("MODIFY_PRECHECK", modifyActivities.get(0).getName());
    }

    @Test
    public void testParseRealMopStructure() {
        // Simulate parsing a few activities from the actual MOP format
        List<String> lines = Arrays.asList(
                "##ACTIVITY_AUSF_UDM_NRF_HEALTH_PRECHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=AUSF_UDM_NRF_HEALTH_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "oc get pods -n ${NODE_NAMESPACE_1} | grep -i http2lb | awk '{print $1, $3}'",
                "oc exec -it @{POD_NAME} -n ${NODE_NAMESPACE_1} -- bash -c \"ping -c 5 ${GW_IP_1}\"",
                "oc get pod -n ${NODE_NAMESPACE_1} -o wide | grep -Pv '\\s+([1-9])\\/\\1\\s'",
                "oc get pods -n ${NODE_NAMESPACE_1} -o wide | grep -i http2lb | awk '{print $7}'",
                "}",
                "",
                "##ACTIVITY_AUSF_UDM_NRF_HEALTH_POSTCHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_11=AUSF_UDM_NRF_HEALTH_POSTCHECK",
                "ACTIVITY_EXECUTION_METHOD_11=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_11={",
                "oc get pods -n ${NODE_NAMESPACE_1} | grep -i http2lb | awk '{print $1, $3}'",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        assertEquals(2, doc.getActivities().size());

        // Precheck activity
        Activity precheck = doc.getActivities().get(0);
        assertEquals("AUSF_UDM_NRF_HEALTH_PRECHECK", precheck.getName());
        assertEquals(ActivityCategory.PRECHECK, precheck.getCategory());
        assertEquals(4, precheck.getActions().get(0).getCommands().size());

        // Postcheck activity
        Activity postcheck = doc.getActivities().get(1);
        assertEquals("AUSF_UDM_NRF_HEALTH_POSTCHECK", postcheck.getName());
        assertEquals(ActivityCategory.POSTCHECK, postcheck.getCategory());
        assertEquals(1, postcheck.getActions().get(0).getCommands().size());
    }
}
