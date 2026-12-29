package io.github.mcchaos.distributedcalculator.frontend.api;

import io.github.mcchaos.distributedcalculator.frontend.history.HistoryRepository;
import io.github.mcchaos.distributedcalculator.frontend.history.StoredResult;
import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import io.github.mcchaos.distributedcalculator.frontend.reply.ReplyConsumer;
import io.github.mcchaos.distributedcalculator.frontend.reply.ReplyUnavailableException;
import io.github.mcchaos.distributedcalculator.frontend.soap.SoapClient;
import io.github.mcchaos.distributedcalculator.frontend.soap.SoapClientException;
import io.github.mcchaos.distributedcalculator.frontend.validation.InvalidRequestException;
import io.github.mcchaos.distributedcalculator.frontend.validation.InputValidator;
import io.github.mcchaos.distributedcalculator.frontend.validation.ValidCalculation;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for submitting calculations and polling their results.
 */
@RestController
public class CalculationController {

    private final InputValidator inputValidator;
    private final PendingResults pendingResults;
    private final ReplyConsumer replyConsumer;
    private final SoapClient soapClient;
    private final HistoryRepository historyRepository;

    public CalculationController(InputValidator inputValidator,
            PendingResults pendingResults,
            ReplyConsumer replyConsumer,
            SoapClient soapClient,
            HistoryRepository historyRepository) {
        this.inputValidator = inputValidator;
        this.pendingResults = pendingResults;
        this.replyConsumer = replyConsumer;
        this.soapClient = soapClient;
        this.historyRepository = historyRepository;
    }

    @PostMapping("/api/calculate")
    public ResponseEntity<?> calculate(@RequestBody(required = false) String body,
            HttpServletRequest request) {
        ValidCalculation calculation;
        try {
            calculation = inputValidator.validate(body);
        } catch (InvalidRequestException ex) {
            return ResponseEntity.badRequest()
                    .body(new ApiModels.ErrorResponse(ex.code(), ex.getMessage()));
        }

        String correlationId = UUID.randomUUID().toString();
        ReplyConsumer.ArmedReply armed;
        try {
            armed = replyConsumer.arm(correlationId, calculation);
        } catch (RuntimeException ex) {
            return unavailable();
        }
        try {
            soapClient.send(
                    correlationId,
                    calculation,
                    request.getHeader("traceparent"),
                    request.getHeader("tracestate"));
            armed.startWaiting();
        } catch (SoapClientException | ReplyUnavailableException ex) {
            armed.abort();
            return unavailable();
        } catch (RuntimeException ex) {
            armed.abort();
            return unavailable();
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new ApiModels.CalculateResponse(correlationId));
    }

    @GetMapping("/api/results/{correlationId}")
    public ResponseEntity<?> result(@PathVariable String correlationId) {
        Instant now = Instant.now();
        PendingResults.Snapshot snapshot = pendingResults.get(correlationId);
        if (snapshot != null && !pendingResults.isExpiredTimeout(snapshot, now)) {
            if (snapshot.status() == PendingResults.Status.PENDING) {
                return ResponseEntity.status(HttpStatus.ACCEPTED)
                        .body(new ApiModels.PendingResponse("pending"));
            }
            return ResponseEntity.ok(new ApiModels.ResultResponse(
                    snapshot.status().name().toLowerCase(Locale.ROOT),
                    snapshot.result(),
                    snapshot.errorCode()));
        }

        StoredResult stored;
        try {
            stored = historyRepository.findByCorrelationId(correlationId);
        } catch (DataAccessException ex) {
            return unavailable();
        }
        if (stored == null) {
            return notFound();
        }
        if ("timeout".equals(stored.status())
                && !HistoryRepository.withinGrace(stored.resolvedAt(), now)) {
            return notFound();
        }
        return ResponseEntity.ok(new ApiModels.ResultResponse(
                stored.status(),
                "error".equals(stored.status()) ? null : stored.result(),
                "error".equals(stored.status()) || "timeout".equals(stored.status())
                        ? stored.errorCode() : null));
    }

    private static ResponseEntity<ApiModels.ErrorResponse> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ApiModels.ErrorResponse("SERVICE_UNAVAILABLE", "Service unavailable"));
    }

    private static ResponseEntity<ApiModels.ErrorResponse> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiModels.ErrorResponse("NOT_FOUND", "Not found"));
    }
}
