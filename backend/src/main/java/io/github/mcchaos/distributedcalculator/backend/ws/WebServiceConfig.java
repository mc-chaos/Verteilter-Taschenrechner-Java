package io.github.mcchaos.distributedcalculator.backend.ws;

import java.util.List;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.unit.DataSize;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.soap.server.SoapMessageDispatcher;
import org.springframework.ws.soap.server.endpoint.SimpleSoapExceptionResolver;
import org.springframework.ws.soap.server.endpoint.SoapFaultAnnotationExceptionResolver;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.SimpleWsdl11Definition;

/** Serves the hand-maintained WSDL under {@code /ws/calculator.wsdl}. */
@Configuration
@EnableWs
public class WebServiceConfig {

    /**
     * The SOAP message factory the {@link MessageDispatcherServlet} parses
     * requests with. The servlet picks it up by its well-known bean name
     * {@code messageFactory}, so the name is required, not cosmetic.
     *
     * <p>The input bound is the hardening knob: a {@code CalculationRequest}
     * carries only {@code a}, {@code b}, {@code operator} plus the
     * correlation header, so 1 MB is generous. The 10 MB framework default
     * would accept far more than any valid message needs. SAAJ already
     * refuses DOCTYPE declarations and external entities, so the size limit
     * is what remains to tighten.</p>
     */
    @Bean
    public SaajSoapMessageFactory messageFactory() {
        SaajSoapMessageFactory messageFactory = new SaajSoapMessageFactory();
        messageFactory.setMaxMessageSize(DataSize.ofMegabytes(1));
        messageFactory.afterPropertiesSet();
        return messageFactory;
    }

    /**
     * The SOAP dispatcher with an explicit exception resolver chain.
     *
     * <p>{@code @EnableWs} registers both resolvers with the framework's
     * default precedences; this bean fixes the chain instead of leaving it to
     * the order in which beans are discovered: an exception annotated with
     * {@code @SoapFault} becomes the fault it declares (a client fault for a
     * bad request), everything else stays the generic server fault of the
     * {@link SimpleSoapExceptionResolver}. The servlet picks this bean up by
     * its well-known name {@code messageReceiver}.</p>
     */
    @Bean
    public SoapMessageDispatcher messageReceiver(
            SoapFaultAnnotationExceptionResolver soapFaultAnnotationExceptionResolver,
            SimpleSoapExceptionResolver simpleSoapExceptionResolver) {
        SoapMessageDispatcher dispatcher = new SoapMessageDispatcher();
        dispatcher.setEndpointExceptionResolvers(List.of(
                soapFaultAnnotationExceptionResolver, simpleSoapExceptionResolver));
        return dispatcher;
    }

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(
            ApplicationContext applicationContext) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(applicationContext);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    @Bean(name = "calculator")
    public SimpleWsdl11Definition calculatorWsdl() {
        SimpleWsdl11Definition definition = new SimpleWsdl11Definition();
        definition.setWsdl(new ClassPathResource("ws/calculator.wsdl"));
        return definition;
    }
}
