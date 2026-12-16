package io.github.mcchaos.distributedcalculator.frontend.soap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.transport.WebServiceMessageSender;
import org.springframework.web.client.RestClient;

/** Wires the SOAP client for the one-way calculation request. */
@Configuration
public class SoapClientConfig {

    /**
     * The Boot RestClient auto-configuration is not on this module's classpath,
     * so the builder is provided here. It stays plain HTTP: the mTLS bundle is
     * applied only to the SOAP connection to the backend, not to the IdP calls
     * made through this builder.
     */
    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public WebServiceMessageSender calculatorMessageSender(
            BackendTokenInterceptor tokenInterceptor,
            ObjectProvider<SslBundles> sslBundles,
            @Value("${spring.http.client.ssl.bundle:}") String sslBundleName) {
        return new BearerTokenMessageSender(tokenInterceptor,
                resolveSslBundle(sslBundles, sslBundleName));
    }

    @Bean
    public WebServiceTemplate calculatorWebServiceTemplate(
            @Value("${calculator.backend.uri:http://backend:8081/ws}") String backendUri,
            WebServiceMessageSender calculatorMessageSender) {
        SaajSoapMessageFactory messageFactory = new SaajSoapMessageFactory();
        // Defense in depth: SAAJ already refuses DOCTYPE declarations and
        // external entities in both its SAX and StAX path, and spring-ws
        // 5.1.0 exposes no setter for those parser flags (there is no
        // setSupportingExternalEntities). The one hardening knob the API does
        // offer is the input bound: set it explicitly instead of relying on
        // the dependency default.
        //
        // 1 MB is derived from the legitimate payload: a CalculationRequest
        // carries only a, b and operator, and the SOAP response is tiny. It
        // leaves ample reserve for the SOAP envelope, the headers (Bearer
        // token, correlation ID) and attachments, while the 10 MB default
        // would accept far more than any valid message needs.
        messageFactory.setMaxMessageSize(DataSize.ofMegabytes(1));
        messageFactory.afterPropertiesSet();
        WebServiceTemplate template = new WebServiceTemplate(messageFactory);
        template.setDefaultUri(backendUri);
        template.setMessageSender(calculatorMessageSender);
        return template;
    }

    /**
     * Resolves the configured client bundle. Without the {@code mtls} profile
     * the property is empty and the SOAP call keeps running over plain HTTP.
     */
    static SslBundle resolveSslBundle(ObjectProvider<SslBundles> sslBundles, String bundleName) {
        if (bundleName == null || bundleName.isBlank()) {
            return null;
        }
        SslBundles bundles = sslBundles.getIfAvailable();
        return bundles == null ? null : bundles.getBundle(bundleName);
    }
}
