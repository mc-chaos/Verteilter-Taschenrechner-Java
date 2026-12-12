package io.github.mcchaos.distributedcalculator.frontend.webui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Checks the timeout display of the static WebUI.
 *
 * <p>The WebUI is plain JavaScript served by nginx and has no JS test runner,
 * so this test asserts the observable display contract directly on the source:
 * the documented message exists in both languages and the {@code timeout}
 * status is rendered with that message. The path is relative to the frontend
 * module, which is the Surefire working directory.</p>
 */
class WebUiTimeoutMessageTest {

    private static final Path APP_JS = Path.of("..", "services", "webui", "app.js");

    @Test
    void definesTheDocumentedTimeoutMessageInBothLanguages() throws IOException {
        String source = Files.readString(APP_JS);

        assertThat(source).contains("timeout: \"calculation not answered\"");
        assertThat(source).contains("timeout: \"Berechnung nicht beantwortet\"");
    }

    @Test
    void rendersTheTimeoutStatusWithTheTimeoutMessage() throws IOException {
        String source = Files.readString(APP_JS);

        assertThat(source).contains("data.status === \"timeout\"");
        assertThat(source).contains("resultArea.textContent = t(\"timeout\")");
    }
}
