package io.github.mcchaos.distributedcalculator.backend.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.ssl.DefaultSslBundleRegistry;
import org.springframework.boot.ssl.NoSuchSslBundleException;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.SslBundles;

class DispatchConfigTest {

    private static final String BUNDLE_NAME = "mtls";

    private final SslBundle bundle = SslBundle.systemDefault();
    private final DefaultSslBundleRegistry registry =
            new DefaultSslBundleRegistry(BUNDLE_NAME, bundle);
    private final ObjectProvider<SslBundles> sslBundles = new StaticListableBeanFactory(
            Map.of("sslBundles", registry)).getBeanProvider(SslBundles.class);

    @Test
    void emptyBundleNameResolvesToNoBundle() {
        assertThat(DispatchConfig.resolveSslBundle(sslBundles, null)).isNull();
        assertThat(DispatchConfig.resolveSslBundle(sslBundles, "")).isNull();
        assertThat(DispatchConfig.resolveSslBundle(sslBundles, "   ")).isNull();
    }

    @Test
    void configuredBundleNameResolvesToTheBundle() {
        assertThat(DispatchConfig.resolveSslBundle(sslBundles, BUNDLE_NAME)).isSameAs(bundle);
    }

    @Test
    void unknownBundleNameFailsAtStartup() {
        assertThatThrownBy(() -> DispatchConfig.resolveSslBundle(sslBundles, "missing-bundle"))
                .isInstanceOf(NoSuchSslBundleException.class)
                .hasMessageContaining("missing-bundle");
    }
}
