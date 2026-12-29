package io.github.mcchaos.distributedcalculator.backend.ws;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.ws.transport.http.MessageDispatcherServlet;

/**
 * Spring WS answers a successful one-way operation with HTTP 202; the
 * calculator contract defines HTTP 200 for accepted requests.
 */
class OneWayMessageDispatcherServlet extends MessageDispatcherServlet {

    @Override
    protected void doService(HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        super.doService(request, new HttpServletResponseWrapper(response) {
            @Override
            public void setStatus(int status) {
                super.setStatus(status == HttpServletResponse.SC_ACCEPTED
                        ? HttpServletResponse.SC_OK : status);
            }
        });
    }
}
