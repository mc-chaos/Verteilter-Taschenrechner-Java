package io.github.mcchaos.distributedcalculator.operator;

import io.github.mcchaos.distributedcalculator.contract.CalculationRequest;
import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** JSON endpoint of one operator instance. */
@RestController
public class OperatorController {

    private final OperatorCalculator calculator;

    public OperatorController(OperatorCalculator calculator) {
        this.calculator = calculator;
    }

    @PostMapping(path = "/calculate",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CalculationResponse> calculate(@RequestBody CalculationRequest request) {
        try {
            return ResponseEntity.ok(new CalculationResponse(calculator.calculate(request), null));
        } catch (OperatorException error) {
            return ResponseEntity.badRequest().body(new CalculationResponse(null, error.code()));
        }
    }
}
