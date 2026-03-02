package com.nce.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Loads and validates the NCE YAML configuration.
 * Uses raw map loading to handle complex nested generic types.
 */
public class ConfigLoader {

    private static final Logger log = LoggerFactory.getLogger(ConfigLoader.class);

    /**
     * Load configuration from a YAML file.
     */
    public NCEConfig load(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            throw new IOException("Config file not found: " + filePath);
        }

        Yaml yaml = new Yaml();
        Map<String, Object> raw;
        try (InputStream is = Files.newInputStream(path)) {
            raw = yaml.load(is);
        }

        if (raw == null) {
            throw new IOException("Empty or invalid config file: " + filePath);
        }

        NCEConfig config = buildConfig(raw);
        validate(config);
        log.info("Loaded config from '{}': {} network elements, {} command configs",
                filePath,
                config.getNetworkElements().size(),
                config.getCommands().size());
        return config;
    }

    @SuppressWarnings("unchecked")
    private NCEConfig buildConfig(Map<String, Object> raw) {
        NCEConfig config = new NCEConfig();

        // Network elements
        List<Map<String, Object>> neList = (List<Map<String, Object>>) raw.get("networkElements");
        if (neList != null) {
            List<NetworkElementConfig> nes = new ArrayList<>();
            for (Map<String, Object> neMap : neList) {
                nes.add(buildNetworkElement(neMap));
            }
            config.setNetworkElements(nes);
        }

        // Activity target mapping
        List<Map<String, Object>> mappingList = (List<Map<String, Object>>) raw.get("activityTargetMapping");
        if (mappingList != null) {
            List<NCEConfig.ActivityTargetMapping> mappings = new ArrayList<>();
            for (Map<String, Object> m : mappingList) {
                NCEConfig.ActivityTargetMapping mapping = new NCEConfig.ActivityTargetMapping();
                mapping.setPattern(getString(m, "pattern"));
                mapping.setTargetNe(getString(m, "targetNe"));
                mappings.add(mapping);
            }
            config.setActivityTargetMapping(mappings);
        }

        // Activity selection
        Map<String, Object> selMap = (Map<String, Object>) raw.get("activitySelection");
        if (selMap != null) {
            ActivitySelectionConfig sel = new ActivitySelectionConfig();
            List<String> types = (List<String>) selMap.get("enabledTypes");
            if (types != null) sel.setEnabledTypes(types);
            if (selMap.containsKey("runPrechecks")) sel.setRunPrechecks((Boolean) selMap.get("runPrechecks"));
            if (selMap.containsKey("runExecution")) sel.setRunExecution((Boolean) selMap.get("runExecution"));
            if (selMap.containsKey("runPostchecks")) sel.setRunPostchecks((Boolean) selMap.get("runPostchecks"));
            config.setActivitySelection(sel);
        }

        // Commands
        Map<String, List<Map<String, Object>>> cmdMap = (Map<String, List<Map<String, Object>>>) raw.get("commands");
        if (cmdMap != null) {
            Map<String, List<CommandConfig>> commands = new LinkedHashMap<>();
            for (Map.Entry<String, List<Map<String, Object>>> entry : cmdMap.entrySet()) {
                List<CommandConfig> cmdConfigs = new ArrayList<>();
                for (Map<String, Object> cmdRaw : entry.getValue()) {
                    cmdConfigs.add(buildCommandConfig(cmdRaw));
                }
                commands.put(entry.getKey(), cmdConfigs);
            }
            config.setCommands(commands);
        }

        // Timeouts
        Map<String, Object> timeoutMap = (Map<String, Object>) raw.get("timeouts");
        if (timeoutMap != null) {
            TimeoutConfig tc = new TimeoutConfig();
            if (timeoutMap.containsKey("connectionTimeoutMs"))
                tc.setConnectionTimeoutMs(toLong(timeoutMap.get("connectionTimeoutMs")));
            if (timeoutMap.containsKey("commandTimeoutMs"))
                tc.setCommandTimeoutMs(toLong(timeoutMap.get("commandTimeoutMs")));
            if (timeoutMap.containsKey("commandRetries"))
                tc.setCommandRetries(toInt(timeoutMap.get("commandRetries")));
            if (timeoutMap.containsKey("retryDelayMs"))
                tc.setRetryDelayMs(toLong(timeoutMap.get("retryDelayMs")));
            config.setTimeouts(tc);
        }

        // Parallel
        if (raw.containsKey("parallelExecution")) {
            config.setParallelExecution((Boolean) raw.get("parallelExecution"));
        }
        if (raw.containsKey("maxParallelConnections")) {
            config.setMaxParallelConnections(toInt(raw.get("maxParallelConnections")));
        }

        return config;
    }

    private NetworkElementConfig buildNetworkElement(Map<String, Object> m) {
        NetworkElementConfig ne = new NetworkElementConfig();
        ne.setId(getString(m, "id"));
        ne.setHost(getString(m, "host"));
        if (m.containsKey("port")) ne.setPort(toInt(m.get("port")));
        ne.setProtocol(getString(m, "protocol", "ssh"));
        ne.setUsername(getString(m, "username"));
        ne.setPassword(getString(m, "password"));
        ne.setKeyFile(getString(m, "keyFile"));
        ne.setNeType(getString(m, "neType"));
        ne.setShellPromptRegex(getString(m, "shellPromptRegex"));
        ne.setInitialCommands(getString(m, "initialCommands"));
        return ne;
    }

    @SuppressWarnings("unchecked")
    private CommandConfig buildCommandConfig(Map<String, Object> m) {
        CommandConfig cc = new CommandConfig();
        if (m.containsKey("index")) cc.setIndex(toInt(m.get("index")));
        cc.setDescription(getString(m, "description"));
        cc.setTargetNe(getString(m, "targetNe"));
        if (m.containsKey("timeoutMs")) cc.setTimeoutMs(toInt(m.get("timeoutMs")));

        // Validation
        Map<String, Object> valMap = (Map<String, Object>) m.get("validation");
        if (valMap != null) {
            ValidationConfig vc = new ValidationConfig();
            if (valMap.containsKey("enabled")) vc.setEnabled((Boolean) valMap.get("enabled"));
            vc.setType(getString(valMap, "type"));
            vc.setExpression(getString(valMap, "expression"));
            if (valMap.containsKey("negate")) vc.setNegate((Boolean) valMap.get("negate"));
            vc.setCriteria(getString(valMap, "criteria"));
            vc.setSuccessMessage(getString(valMap, "successMessage"));
            vc.setFailureMessage(getString(valMap, "failureMessage"));
            cc.setValidation(vc);
        }

        // Extract - supports both plain string (first mode) and full {pattern, mode} form
        Map<String, Object> extractRaw = (Map<String, Object>) m.get("extract");
        if (extractRaw != null) {
            Map<String, ExtractConfig> extract = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : extractRaw.entrySet()) {
                Object val = entry.getValue();
                if (val instanceof String) {
                    // Shorthand: "VARNAME: pattern" → first-match mode
                    extract.put(entry.getKey(), new ExtractConfig((String) val));
                } else if (val instanceof Map) {
                    Map<String, Object> ecMap = (Map<String, Object>) val;
                    ExtractConfig ec = new ExtractConfig();
                    ec.setPattern(getString(ecMap, "pattern"));
                    ec.setMode(getString(ecMap, "mode", "first"));
                    extract.put(entry.getKey(), ec);
                }
            }
            cc.setExtract(extract);
        }

        // ForEach - dynamic command expansion
        Map<String, Object> forEachMap = (Map<String, Object>) m.get("forEach");
        if (forEachMap != null) {
            ForEachConfig fe = new ForEachConfig();
            fe.setSourceVar(getString(forEachMap, "sourceVar"));
            fe.setItemVar(getString(forEachMap, "itemVar"));
            if (forEachMap.containsKey("commandCount")) fe.setCommandCount(toInt(forEachMap.get("commandCount")));
            cc.setForEach(fe);
        }

        return cc;
    }

    private String getString(Map<String, Object> m, String key) {
        Object val = m.get(key);
        return val != null ? val.toString() : null;
    }

    private String getString(Map<String, Object> m, String key, String defaultVal) {
        Object val = m.get(key);
        return val != null ? val.toString() : defaultVal;
    }

    private int toInt(Object val) {
        if (val instanceof Number) return ((Number) val).intValue();
        return Integer.parseInt(val.toString());
    }

    private long toLong(Object val) {
        if (val instanceof Number) return ((Number) val).longValue();
        return Long.parseLong(val.toString());
    }

    /**
     * Validate the loaded configuration for required fields.
     */
    private void validate(NCEConfig config) throws IOException {
        if (config.getNetworkElements() == null || config.getNetworkElements().isEmpty()) {
            throw new IOException("Config must define at least one networkElement");
        }

        for (NetworkElementConfig ne : config.getNetworkElements()) {
            if (ne.getId() == null || ne.getId().isEmpty()) {
                throw new IOException("Each networkElement must have an 'id'");
            }
            if (ne.getHost() == null || ne.getHost().isEmpty()) {
                throw new IOException("NetworkElement '" + ne.getId() + "' must have a 'host'");
            }
            if (ne.isSsh() && ne.getUsername() == null) {
                throw new IOException("SSH networkElement '" + ne.getId() + "' must have a 'username'");
            }
        }

        if (config.getTimeouts() == null) {
            config.setTimeouts(new TimeoutConfig());
        }

        if (config.getActivitySelection() == null) {
            config.setActivitySelection(new ActivitySelectionConfig());
        }
    }
}
