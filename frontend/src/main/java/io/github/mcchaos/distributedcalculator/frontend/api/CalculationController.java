package io.github.mcchaos.distributedcalculator.frontend.api;

import io.github.mcchaos.distributedcalculator.frontend.api.ApiModels.ErrorResponse;
import io.github.mcchaos.distributedcalculator.frontend.history.HistoryRepository;
import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import io.github.mcchaos.distributedcalculator.frontend.pending.TimeoutWriter;
import io.github.mcchaos.distributedcalculator.frontend.reply.ReplyConsumer;
import io.github.mcchaos.distributedcalculator.frontend.soap.SoapCalculationClient;
import io.github.mcchaos.distributedcalculator.frontend.validation.CalculationInputValidator;
import io.github.mcchaos.distributedcalculator.frontend.validation.CalculationInputValidator.ValidatedInput;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for the WebUI. */
@RestController
@RequestMapping("/api")
public class CalculationController {

    private final CalculationInputValidator validator;
    private final ReplyConsumer replyConsumer;
    private final SoapCalculationClient soapClient;
    private final PendingResults pending;
    private final TimeoutWriter timeoutWriter;
    private final CallerSubject callerSubject;
    private final HistoryRepository history;
    private final ObjectProvider<Tracer> tracerProvider;

    public CalculationController(CalculationInputValidator validator,
                                 ReplyConsumer replyConsumer,
                                 SoapCalculationClient soapClient,
                                 PendingResults pending,
                                 TimeoutWriter timeoutWriter,
                                 CallerSubject callerSubject,
                                 HistoryRepository history,
                                 ObjectProvider<Tracer> tracerProvider) {
        this.validator = validator;
        this.replyConsumer = replyConsumer;
        this.soapClient = soapClient;
        this.pending = pending;
        this.timeoutWriter = timeoutWriter;
        this.callerSubject = callerSubject;
        this.history = history;
        this.tracerProvider = tracerProvider;
    }

    @PostMapping("/calculate")
    public ResponseEntity<?> calculate(
            @RequestBody(required = false) ApiModels.CalculationInput input) {
        ValidatedInput validated = validator.validate(input);
        String correlationId = UUID.randomUUID().toString();
        // The owner is bound at arm time from the validated token, never from
        // the request body (DH section 3).
        String owner = callerSubject.currentSubject();
        tagCorrelationId(correlationId);

        try {
            // Arm the reply consumer before the SOAP request leaves; the
            // in-memory entry is bound to the validated principal at arm time.
            replyConsumer.arm(correlationId, owner);
            // Persist the timeout decision with the armed submission values;
            // no reply value is available or used at expiry.
            pending.onTimeout(correlationId, decidedAt -> timeoutWriter.record(
                    correlationId, owner, validated.a(), validated.b(), validated.operator(), decidedAt));
            soapClient.send(correlationId, validated);
        } catch (RuntimeException error) {
            replyConsumer.disarm(correlationId);
            pending.remove(correlationId);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ErrorResponse("SERVICE_UNAVAILABLE", "Calculation service unavailable"));
        }
        return ResponseEntity.accepted().body(new ApiModels.CorrelationResponse(correlationId));
    }

    @GetMapping("/results/{correlationId}")
    public ResponseEntity<?> result(@PathVariable String correlationId) {
        String callerSub = callerSubject.currentSubject();
        // Stage 1: the in-memory snapshot, served to its armed owner only.
        PendingResults.Snapshot snapshot = pending.get(correlationId, callerSub);
        if (snapshot != null) {
            return answer(snapshot.status(), snapshot.result(), snapshot.errorCode());
        }
        // Stage 2: never consult the snapshot for a foreign caller; evaluate
        // only the stored atomic predicate. Every refusal is the same 404.
        Optional<HistoryRepository.StoredResult> stored = history.findReadable(
                correlationId, callerSub, callerSubject.isAdmin(), Instant.now());
        if (stored.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("NOT_FOUND", "Unknown correlation id"));
        }
        HistoryRepository.StoredResult row = stored.get();
        return answer(row.status(), row.result(), row.errorCode());
    }

    @GetMapping("/history")
    public List<ApiModels.HistoryEntry> history() {
        return history.findHistory(callerSubject.currentSubject(), callerSubject.isAdmin());
    }

    private static ResponseEntity<?> answer(String status, String result, String errorCode) {
        if (PendingResults.PENDING.equals(status)) {
            return ResponseEntity.accepted().body(Map.of("status", PendingResults.PENDING));
        }
        return ResponseEntity.ok(new ApiModels.ResultResponse(status, result, errorCode));
    }

    private void tagCorrelationId(String correlationId) {
        Tracer tracer = tracerProvider.getIfAvailable();
        Span span = tracer == null ? null : tracer.currentSpan();
        if (span != null) {
            span.tag("correlationId", correlationId);
            span.tag("correlation.id", correlationId);
        }
    }
}
