package io.github.mcchaos.distributedcalculator.frontend.soap;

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

class SoapClientConfigTest {

    private static final String BUNDLE_NAME = "mtls";

    private final SslBundle bundle = SslBundle.systemDefault();
    private final DefaultSslBundleRegistry registry =
            new DefaultSslBundleRegistry(BUNDLE_NAME, bundle);
    private final ObjectProvider<SslBundles> sslBundles = new StaticListableBeanFactory(
            Map.of("sslBundles", registry)).getBeanProvider(SslBundles.class);

    @Test
    void emptyBundleNameResolvesToNoBundle() {
        assertThat(SoapClientConfig.resolveSslBundle(sslBundles, null)).isNull();
        assertThat(SoapClientConfig.resolveSslBundle(sslBundles, "")).isNull();
        assertThat(SoapClientConfig.resolveSslBundle(sslBundles, "   ")).isNull();
    }

    @Test
    void configuredBundleNameResolvesToTheBundle() {
        assertThat(SoapClientConfig.resolveSslBundle(sslBundles, BUNDLE_NAME)).isSameAs(bundle);
    }

    @Test
    void unknownBundleNameFailsAtStartup() {
        assertThatThrownBy(() -> SoapClientConfig.resolveSslBundle(sslBundles, "missing-bundle"))
                .isInstanceOf(NoSuchSslBundleException.class)
                .hasMessageContaining("missing-bundle");
    }
}
