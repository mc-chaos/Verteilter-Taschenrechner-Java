package io.github.mcchaos.distributedcalculator.frontend.support;

import com.jayway.jsonpath.JsonPath;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public final class ApiAssertions {

    private ApiAssertions() {
    }

    public static void assertNoInternals(String body) {
        assertThat(body)
                .as("response must not leak internals")
                .doesNotContain("Exception")
                .doesNotContain("java.")
                .doesNotContain("io.github.mcchaos")
                .doesNotContain("org.springframework")
                .doesNotContain(".java:")
                .doesNotContain("/home/")
                .doesNotContain("\tat ");
    }

    public static Map<String, Object> assertGenericError(HttpResponse<String> response,
            int expectedStatus, String expectedCode) {
        assertThat(response.statusCode())
                .as("status code, body=%s", response.body())
                .isEqualTo(expectedStatus);
        assertNoInternals(response.body());
        Map<String, Object> body = readObject(response.body());
        assertThat(body).as("generic error schema").containsOnlyKeys("code", "message");
        assertThat(body.get("code")).isInstanceOf(String.class);
        String code = (String) body.get("code");
        assertThat(code).isNotBlank();
        if (expectedCode != null) {
            assertThat(code).isEqualTo(expectedCode);
        }
        assertThat(body.get("message")).isInstanceOf(String.class);
        assertThat((String) body.get("message")).isNotBlank();
        return body;
    }

    public static Map<String, Object> readObject(String body) {
        return JsonPath.read(body, "$");
    }

    public static List<Map<String, Object>> readList(String body) {
        return JsonPath.read(body, "$");
    }
}
