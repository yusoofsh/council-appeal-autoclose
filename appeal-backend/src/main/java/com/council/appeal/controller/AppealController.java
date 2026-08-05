package com.council.appeal.controller;

import com.council.appeal.internet.entity.Appeal;
import com.council.appeal.internet.repository.AppealRepository;
import com.council.appeal.intranet.entity.IntranetAppeal;
import com.council.appeal.intranet.repository.IntranetAppealRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST API for appeals.
 */
@RestController
@RequestMapping("/appeals")
@CrossOrigin(origins = "*") // For demo only - restrict in production
public class AppealController {

    private static final Logger log = LoggerFactory.getLogger(AppealController.class);

    private final AppealRepository appealRepository;
    private final IntranetAppealRepository intranetAppealRepository;

    public AppealController(AppealRepository appealRepository,
                            IntranetAppealRepository intranetAppealRepository) {
        this.appealRepository = appealRepository;
        this.intranetAppealRepository = intranetAppealRepository;
    }

    /**
     * Submit a new appeal (public-facing, writes to internet_db only).
     */
    @PostMapping
    public ResponseEntity<Appeal> submitAppeal(@Valid @RequestBody AppealSubmissionRequest request) {
        log.info("Received appeal submission from {}: {}", request.getCustomerName(), request.getSubject());

        Appeal appeal = Appeal.builder()
                .customerName(request.getCustomerName())
                .subject(request.getSubject())
                .message(request.getMessage())
                .submittedAt(LocalDateTime.now())
                .build();

        Appeal saved = appealRepository.save(appeal);
        log.info("Appeal ID {} saved to internet_db", saved.getId());

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /**
     * List all appeals in intranet_db (staff view).
     */
    @GetMapping
    public ResponseEntity<List<IntranetAppeal>> listAppeals() {
        List<IntranetAppeal> appeals = intranetAppealRepository.findAll();
        return ResponseEntity.ok(appeals);
    }

    /**
     * Get a specific appeal by ID (staff view from intranet_db).
     */
    @GetMapping("/{id}")
    public ResponseEntity<IntranetAppeal> getAppeal(@PathVariable Long id) {
        return intranetAppealRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Post officer response (sets status to AWAITING_CUSTOMER).
     */
    @PostMapping("/{id}/respond")
    public ResponseEntity<IntranetAppeal> respondToAppeal(
            @PathVariable Long id,
            @Valid @RequestBody OfficerResponseRequest request) {

        return intranetAppealRepository.findById(id)
                .map(appeal -> {
                    appeal.setOfficerResponse(request.getResponse());
                    appeal.setStatus(IntranetAppeal.AppealStatus.AWAITING_CUSTOMER);
                    appeal.setRespondedAt(LocalDateTime.now());

                    IntranetAppeal updated = intranetAppealRepository.save(appeal);
                    log.info("Officer responded to appeal ID {}, status now AWAITING_CUSTOMER", id);

                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    public static class AppealSubmissionRequest {
        @NotBlank(message = "Customer name is required")
        private String customerName;

        @NotBlank(message = "Subject is required")
        private String subject;

        @NotBlank(message = "Message is required")
        private String message;

        public AppealSubmissionRequest() {
        }

        public String getCustomerName() {
            return customerName;
        }

        public void setCustomerName(String customerName) {
            this.customerName = customerName;
        }

        public String getSubject() {
            return subject;
        }

        public void setSubject(String subject) {
            this.subject = subject;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    public static class OfficerResponseRequest {
        @NotBlank(message = "Officer response is required")
        private String response;

        public OfficerResponseRequest() {
        }

        public String getResponse() {
            return response;
        }

        public void setResponse(String response) {
            this.response = response;
        }
    }
}
