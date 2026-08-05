package com.council.appeal.service;

import com.council.appeal.internet.entity.Appeal;
import com.council.appeal.internet.repository.AppealRepository;
import com.council.appeal.intranet.entity.IntranetAppeal;
import com.council.appeal.intranet.repository.IntranetAppealRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Copies appeals from internet_db (source of truth) into intranet_db (staff workflow).
 */
@Service
public class AppealSyncService {

    private static final Logger log = LoggerFactory.getLogger(AppealSyncService.class);

    private final AppealRepository appealRepository;
    private final IntranetAppealRepository intranetAppealRepository;

    public AppealSyncService(AppealRepository appealRepository,
                             IntranetAppealRepository intranetAppealRepository) {
        this.appealRepository = appealRepository;
        this.intranetAppealRepository = intranetAppealRepository;
    }

    /**
     * Idempotent by construction: intranet_db reuses the internet_db id as its
     * primary key, so an already-copied appeal is skipped on the existsById check.
     * Running this twice in a row copies nothing the second time.
     *
     * @return number of appeals newly copied
     */
    @Transactional("intranetTransactionManager")
    public int syncNewAppeals() {
        List<Appeal> allAppeals = appealRepository.findAll();
        int syncedCount = 0;

        for (Appeal appeal : allAppeals) {
            if (intranetAppealRepository.existsById(appeal.getId())) {
                continue;
            }

            IntranetAppeal intranetAppeal = IntranetAppeal.builder()
                    .id(appeal.getId())
                    .customerName(appeal.getCustomerName())
                    .subject(appeal.getSubject())
                    .message(appeal.getMessage())
                    .submittedAt(appeal.getSubmittedAt())
                    .status(IntranetAppeal.AppealStatus.OPEN)
                    .build();

            intranetAppealRepository.save(intranetAppeal);
            syncedCount++;

            log.info("Synced appeal id={} customer='{}' subject='{}' -> status=OPEN",
                    appeal.getId(), appeal.getCustomerName(), appeal.getSubject());
        }

        return syncedCount;
    }
}
