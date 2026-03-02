package com.nce.connection;

import com.nce.config.NetworkElementConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.cert.X509Certificate;

/**
 * REST/HTTP connection for API-based network element interaction.
 */
public class RestConnection implements CommandTransport {

    private static final Logger log = LoggerFactory.getLogger(RestConnection.class);

    private final NetworkElementConfig config;
    private final long connectionTimeoutMs;
    private boolean connected;

    public RestConnection(NetworkElementConfig config, long connectionTimeoutMs) {
        this.config = config;
        this.connectionTimeoutMs = connectionTimeoutMs;
    }

    @Override
    public void connect() throws IOException {
        // REST is stateless - just validate connectivity with a HEAD request
        try {
            String baseUrl = buildBaseUrl();
            log.info("Validating REST connectivity to '{}' at {}", config.getId(), baseUrl);

            HttpURLConnection conn = createConnection(baseUrl);
            conn.setRequestMethod("HEAD");
            conn.setConnectTimeout((int) connectionTimeoutMs);
            conn.setReadTimeout((int) connectionTimeoutMs);
            conn.connect();
            int status = conn.getResponseCode();
            conn.disconnect();

            log.info("REST endpoint '{}' responded with status {}", config.getId(), status);
            connected = true;
        } catch (Exception e) {
            throw new IOException("REST connection validation failed for '" + config.getId() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public String execute(String command, long timeoutMs) throws IOException {
        // Command format: "METHOD URL [BODY]"
        // e.g., "GET /api/v1/pods" or "POST /api/v1/config {\"key\":\"value\"}"
        String[] parts = command.trim().split("\\s+", 3);
        String method = parts.length > 0 ? parts[0].toUpperCase() : "GET";
        String path = parts.length > 1 ? parts[1] : "/";
        String body = parts.length > 2 ? parts[2] : null;

        String url = buildBaseUrl() + path;
        log.debug("[{}] REST {} {}", config.getId(), method, url);

        HttpURLConnection conn = createConnection(url);
        conn.setRequestMethod(method);
        conn.setConnectTimeout((int) timeoutMs);
        conn.setReadTimeout((int) timeoutMs);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("Content-Type", "application/json");

        // Basic auth
        if (config.getUsername() != null && config.getPassword() != null) {
            String auth = config.getUsername() + ":" + config.getPassword();
            String encoded = java.util.Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            conn.setRequestProperty("Authorization", "Basic " + encoded);
        }

        // Send body
        if (body != null && !body.isEmpty()) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }

        // Read response
        int statusCode = conn.getResponseCode();
        InputStream responseStream = (statusCode >= 200 && statusCode < 400)
                ? conn.getInputStream()
                : conn.getErrorStream();

        String responseBody = "";
        if (responseStream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(responseStream, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                responseBody = sb.toString();
            }
        }

        conn.disconnect();
        log.debug("[{}] REST response: {} ({} chars)", config.getId(), statusCode, responseBody.length());

        return "HTTP " + statusCode + "\n" + responseBody;
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public void disconnect() {
        connected = false;
        log.info("REST connection '{}' closed", config.getId());
    }

    @Override
    public String getId() {
        return config.getId();
    }

    private String buildBaseUrl() {
        String protocol = config.getPort() == 443 ? "https" : "http";
        return protocol + "://" + config.getHost() + ":" + config.getPort();
    }

    private HttpURLConnection createConnection(String urlStr) throws IOException {
        URL url = new URL(urlStr);
        HttpURLConnection conn;

        if (urlStr.startsWith("https")) {
            HttpsURLConnection httpsConn = (HttpsURLConnection) url.openConnection();
            httpsConn.setSSLSocketFactory(createTrustAllSocketFactory());
            httpsConn.setHostnameVerifier(new HostnameVerifier() {
                @Override
                public boolean verify(String hostname, SSLSession session) {
                    return true;
                }
            });
            conn = httpsConn;
        } else {
            conn = (HttpURLConnection) url.openConnection();
        }

        return conn;
    }

    private SSLSocketFactory createTrustAllSocketFactory() {
        try {
            TrustManager[] trustAll = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }

                        @Override
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {
                        }
                    }
            };
            SSLContext sc = SSLContext.getInstance("TLS");
            sc.init(null, trustAll, new java.security.SecureRandom());
            return sc.getSocketFactory();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create trust-all SSL context", e);
        }
    }
}
