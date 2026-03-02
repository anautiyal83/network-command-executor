package com.nce.parser;

import com.nce.model.*;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class MopParserTest {

    private final MopParser parser = new MopParser();

    @Test
    public void testParseSimpleActivity() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_HEALTH_PRECHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=HEALTH_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "oc get pods -n namespace1",
                "oc get nodes",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        assertEquals(1, doc.getActivities().size());
        Activity activity = doc.getActivities().get(0);
        assertEquals("HEALTH_PRECHECK", activity.getName());
        assertEquals(ActivityType.CREATE, activity.getType());
        assertEquals(ActivityCategory.PRECHECK, activity.getCategory());
        assertFalse(activity.isOptional());
        assertEquals(1, activity.getActions().size());

        ActionEntry action = activity.getActions().get(0);
        assertEquals("HEALTH_PRECHECK", action.getName());
        assertEquals(ExecutionMethod.CLI, action.getMethod());
        assertEquals(2, action.getCommands().size());
        assertEquals("oc get pods -n namespace1", action.getCommands().get(0).getCommand());
        assertEquals("oc get nodes", action.getCommands().get(1).getCommand());
    }

    @Test
    public void testSkipBlockMarkers() {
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
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        Activity activity = doc.getActivities().get(0);
        assertTrue(activity.isOptional());
        assertEquals(1, activity.getActions().size());

        List<CommandLine> cmds = activity.getActions().get(0).getCommands();
        assertEquals(1, cmds.size());
        assertEquals("oc apply -f config.yaml", cmds.get(0).getCommand());
    }

    @Test
    public void testSkipComments() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_NRF_ROLLBACK",
                "$CREATE_ROLLBACK",
                "ACTIVITY_EXECUTION_ROLLBACK_1=NRF_ROLLBACK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "config t",
                "$Block1",
                "no REGISTERS NIM NimConf NRFList entry1\t#BID_SOME_REFERENCE",
                "$Block1",
                "commit",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        Activity activity = doc.getActivities().get(0);
        assertEquals(ActivityType.CREATE_ROLLBACK, activity.getType());
        assertEquals(ActivityCategory.ROLLBACK, activity.getCategory());

        ActionEntry action = activity.getActions().get(0);
        assertTrue(action.isRollbackAction());
        assertEquals(3, action.getCommands().size());
        assertEquals("config t", action.getCommands().get(0).getCommand());
        // #BID_ comment should be stripped from the command
        assertEquals("no REGISTERS NIM NimConf NRFList entry1", action.getCommands().get(1).getCommand());
        assertEquals("commit", action.getCommands().get(2).getCommand());
    }

    @Test
    public void testMultipleActivities() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_FIRST_PRECHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=FIRST_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "cmd1",
                "}",
                "",
                "##ACTIVITY_SECOND_EXECUTION",
                "$MODIFY",
                "ACTIVITY_EXECUTION_ACTION_2=SECOND_EXECUTION",
                "ACTIVITY_EXECUTION_METHOD_2=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_2={",
                "cmd2",
                "cmd3",
                "}",
                "",
                "##ACTIVITY_THIRD_POSTCHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_3=THIRD_POSTCHECK",
                "ACTIVITY_EXECUTION_METHOD_3=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_3={",
                "cmd4",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");

        assertEquals(3, doc.getActivities().size());

        assertEquals(ActivityCategory.PRECHECK, doc.getActivities().get(0).getCategory());
        assertEquals(ActivityCategory.EXECUTION, doc.getActivities().get(1).getCategory());
        assertEquals(ActivityCategory.POSTCHECK, doc.getActivities().get(2).getCategory());

        assertEquals(ActivityType.CREATE, doc.getActivities().get(0).getType());
        assertEquals(ActivityType.MODIFY, doc.getActivities().get(1).getType());
        assertEquals(ActivityType.CREATE, doc.getActivities().get(2).getType());
    }

    @Test
    public void testCategoryDerivation() {
        assertEquals(ActivityCategory.PRECHECK, ActivityCategory.fromActivityName("AUSF_UDM_NRF_HEALTH_PRECHECK"));
        assertEquals(ActivityCategory.POSTCHECK, ActivityCategory.fromActivityName("AUSF_UDM_NRF_HEALTH_POSTCHECK"));
        assertEquals(ActivityCategory.ROLLBACK, ActivityCategory.fromActivityName("AUSF_UDM_NRF_ROLLBACK"));
        assertEquals(ActivityCategory.EXECUTION, ActivityCategory.fromActivityName("AUSF_UDM_NRF_NAD_EXECUTION"));
        assertEquals(ActivityCategory.EXECUTION, ActivityCategory.fromActivityName("AUSF_UDM_NRF_CREATE_REGISTRATION_EXECUTION"));
    }

    @Test
    public void testActivityTypeFromString() {
        assertEquals(ActivityType.CREATE, ActivityType.fromString("$CREATE"));
        assertEquals(ActivityType.MODIFY, ActivityType.fromString("$MODIFY"));
        assertEquals(ActivityType.CREATE_ROLLBACK, ActivityType.fromString("$CREATE_ROLLBACK"));
        assertEquals(ActivityType.MODIFY_ROLLBACK, ActivityType.fromString("$MODIFY_ROLLBACK"));
        assertEquals(ActivityType.CREATE_MODIFY_ROLLBACK, ActivityType.fromString("$CREATE_MODIFY_ROLLBACK"));
    }

    @Test
    public void testFindActivityByActionName() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_TEST_PRECHECK",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=MY_PRECHECK",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "cmd1",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");
        Activity found = doc.findActivityByActionName("MY_PRECHECK");
        assertNotNull(found);
        assertEquals("TEST_PRECHECK", found.getName());

        assertNull(doc.findActivityByActionName("NONEXISTENT"));
    }

    @Test
    public void testSkipEmptyLines() {
        List<String> lines = Arrays.asList(
                "##ACTIVITY_TEST_EXECUTION",
                "$CREATE",
                "ACTIVITY_EXECUTION_ACTION_1=TEST_EXEC",
                "ACTIVITY_EXECUTION_METHOD_1=CLI",
                "ACTIVITY_EXECUTION_PAYLOAD_1={",
                "",
                "  ",
                "cmd1",
                "",
                "cmd2",
                "}"
        );

        MopDocument doc = parser.parseLines(lines, "test.mop");
        List<CommandLine> cmds = doc.getActivities().get(0).getActions().get(0).getCommands();
        assertEquals(2, cmds.size());
    }
}
