package io.github.mcchaos.distributedcalculator;

import java.io.File;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import javax.net.ssl.HttpsURLConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private record HttpsProbe(boolean reachable, int status) {
    }

    private static final class HttpsProbeHolder {
        private static final HttpsProbe VALUE = probe();
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        HttpsProbe probe = HttpsProbeHolder.VALUE;
        body.put("status", "ok");
        body.put("javaVersion", System.getProperty("java.version"));
        body.put("timeZone", TimeZone.getDefault().getID());
        body.put("locale", Locale.getDefault().toLanguageTag());
        body.put("tmpWritable", tmpWritable());
        body.put("httpsReachable", probe.reachable());
        body.put("httpsStatus", probe.status());
        body.put("user", System.getProperty("user.name"));
        return body;
    }

    private boolean tmpWritable() {
        try {
            File file = File.createTempFile("spike-", ".tmp",
                    new File(System.getProperty("java.io.tmpdir")));
            return file.delete();
        } catch (Exception e) {
            return false;
        }
    }

    private static HttpsProbe probe() {
        try {
            HttpsURLConnection connection =
                    (HttpsURLConnection) URI.create("https://repo.maven.apache.org").toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            connection.setRequestMethod("HEAD");
            int status = connection.getResponseCode();
            connection.disconnect();
            return new HttpsProbe(true, status);
        } catch (Exception e) {
            log.warn("HTTPS probe to repo.maven.apache.org failed: {}", e.getMessage());
            return new HttpsProbe(false, -1);
        }
    }
}
