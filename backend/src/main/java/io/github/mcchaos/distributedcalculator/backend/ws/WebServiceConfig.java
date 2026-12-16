package io.github.mcchaos.distributedcalculator.backend.ws;

import java.util.List;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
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
