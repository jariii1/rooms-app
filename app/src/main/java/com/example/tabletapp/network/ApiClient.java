// Lives in the network package. The only class that talks to the server.
package com.example.tabletapp.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ApiClient {

    // The API address. No "docs#/" here, because that is only the Swagger page.
    // The IP must match the domain in network_security_config.xml.
    private static final String BASE_URL = "http://10.240.72.28/comp2000/coursework";

    // Your own database ID, created with create_student. Never the shared one.
    public static final String STUDENT_ID = "ngoni_123";

    // Sends a GET request and returns the status code and body.
    // Call this only from a worker thread.
    public static ApiResponse get(String path) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(BASE_URL + path).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000); // give up if connecting takes over 10 seconds
        conn.setReadTimeout(10000);    // give up if the reply takes over 10 seconds

        try {
            int code = conn.getResponseCode();

            // Success replies come from getInputStream(). Error replies come from getErrorStream().
            InputStream in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();

            String body = readAll(in);
            return new ApiResponse(code, body);
        } finally {
            // Always close the connection, even if something fails above.
            conn.disconnect();
        }
    }

    // Reads the whole stream once, line by line, and joins it into one string.
    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return ""; // no body was sent
        }
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader =
                     new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
        }
        return text.toString();
    }

    // Holds the reply: the status code (200, 404, ...) and the body text.
    public static class ApiResponse {
        public final int code;
        public final String body;

        public ApiResponse(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }
}