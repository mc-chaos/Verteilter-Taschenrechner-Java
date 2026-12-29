package io.github.mcchaos.distributedcalculator.frontend.api;

import io.github.mcchaos.distributedcalculator.frontend.history.HistoryRepository;
import io.github.mcchaos.distributedcalculator.frontend.history.HistoryRow;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint returning the newest stored calculation rows.
 */
@RestController
public class HistoryController {

    private final HistoryRepository historyRepository;

    public HistoryController(HistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @GetMapping("/api/history")
    public ResponseEntity<?> history() {
        try {
            List<HistoryRow> rows = historyRepository.findLatest();
            return ResponseEntity.ok(rows);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ApiModels.ErrorResponse("SERVICE_UNAVAILABLE", "Service unavailable"));
        }
    }
}
