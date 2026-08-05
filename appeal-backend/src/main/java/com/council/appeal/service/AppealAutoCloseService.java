package com.council.appeal.service;

import com.council.appeal.intranet.entity.IntranetAppeal;
import com.council.appeal.intranet.repository.IntranetAppealRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Closes appeals the customer never replied to.
 */
@Service
public class AppealAutoCloseService {

    private static final Logger log = LoggerFactory.getLogger(AppealAutoCloseService.class);

    /** Days of customer silence after an officer response before the appeal auto-closes. */
    public static final int STALE_DAYS = 7;

    public static final String CLOSE_REASON = "auto-closed: no customer reply";

    private final IntranetAppealRepository intranetAppealRepository;

    public AppealAutoCloseService(IntranetAppealRepository intranetAppealRepository) {
        this.intranetAppealRepository = intranetAppealRepository;
    }

    /**
     * Closes only appeals that are AWAITING_CUSTOMER and whose respondedAt is
     * strictly older than the cutoff. OPEN appeals (never answered) and already
     * CLOSED appeals are untouched — the status filter is what protects them.
     *
     * @return number of appeals closed
     */
    @Transactional("intranetTransactionManager")
    public int autoCloseStaleAppeals() {
        LocalDateTime cutoff = LocalDateTime.now().minus(STALE_DAYS, ChronoUnit.DAYS);

        List<IntranetAppeal> staleAppeals = intranetAppealRepository
                .findStaleAwaitingCustomerAppeals(
                        IntranetAppeal.AppealStatus.AWAITING_CUSTOMER,
                        cutoff);

        int closedCount = 0;
        for (IntranetAppeal appeal : staleAppeals) {
            appeal.setStatus(IntranetAppeal.AppealStatus.CLOSED);
            appeal.setClosedAt(LocalDateTime.now());
            appeal.setCloseReason(CLOSE_REASON);

            intranetAppealRepository.save(appeal);
            closedCount++;

            log.info("Auto-closed appeal id={} customer='{}' respondedAt={} (cutoff={})",
                    appeal.getId(), appeal.getCustomerName(), appeal.getRespondedAt(), cutoff);
        }

        return closedCount;
    }
}
