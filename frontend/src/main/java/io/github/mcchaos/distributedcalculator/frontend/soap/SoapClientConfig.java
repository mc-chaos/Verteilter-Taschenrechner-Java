package io.github.mcchaos.distributedcalculator.frontend.soap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.transport.WebServiceMessageSender;
import org.springframework.web.client.RestClient;

/** Wires the SOAP client for the one-way calculation request. */
@Configuration
public class SoapClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public WebServiceMessageSender calculatorMessageSender(BackendTokenInterceptor tokenInterceptor) {
        return new BearerTokenMessageSender(tokenInterceptor);
    }

    @Bean
    public WebServiceTemplate calculatorWebServiceTemplate(
            @Value("${calculator.backend.uri:http://backend:8081/ws}") String backendUri,
            WebServiceMessageSender calculatorMessageSender) {
        SaajSoapMessageFactory messageFactory = new SaajSoapMessageFactory();
        messageFactory.afterPropertiesSet();
        WebServiceTemplate template = new WebServiceTemplate(messageFactory);
        template.setDefaultUri(backendUri);
        template.setMessageSender(calculatorMessageSender);
        return template;
    }
}
