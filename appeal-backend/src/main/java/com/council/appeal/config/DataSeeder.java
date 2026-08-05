package com.council.appeal.config;

import com.council.appeal.internet.entity.Appeal;
import com.council.appeal.internet.repository.AppealRepository;
import com.council.appeal.intranet.entity.IntranetAppeal;
import com.council.appeal.intranet.repository.IntranetAppealRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Seeds demo data on startup.
 *
 * Deliberately mixed ages so the demo is meaningful on first run:
 *  - Appeals 1-2 sit in internet_db ONLY (the sync job has work to do).
 *  - Appeal 3 is OPEN (synced, no officer response yet).
 *  - Appeal 4 responded 8 days ago  -> auto-close job MUST close it.
 *  - Appeal 5 responded 6 days ago  -> auto-close job MUST NOT touch it (boundary).
 *  - Appeal 6 already CLOSED        -> auto-close job must not re-close/re-stamp it.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppealRepository appealRepository;
    private final IntranetAppealRepository intranetAppealRepository;

    public DataSeeder(AppealRepository appealRepository,
                      IntranetAppealRepository intranetAppealRepository) {
        this.appealRepository = appealRepository;
        this.intranetAppealRepository = intranetAppealRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (appealRepository.count() > 0) {
            log.info("Seed data already present, skipping.");
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        // --- internet_db: all six raw appeals as the customer submitted them ---
        Appeal a1 = appealRepository.save(Appeal.builder()
                .customerName("Aisha Rahman")
                .subject("Parking fine PCN-4471 issued in error")
                .message("I was parked in a permit bay I hold a valid permit for. Photo attached.")
                .submittedAt(now.minusHours(2))
                .build());

        Appeal a2 = appealRepository.save(Appeal.builder()
                .customerName("Tom Whitfield")
                .subject("Bin collection missed three weeks running")
                .message("Requesting a refund on the garden waste subscription for the missed period.")
                .submittedAt(now.minusHours(6))
                .build());

        Appeal a3 = appealRepository.save(Appeal.builder()
                .customerName("Priya Nair")
                .subject("Council tax single-person discount removed")
                .message("The discount was removed without notice. I still live alone at this address.")
                .submittedAt(now.minusDays(2))
                .build());

        Appeal a4 = appealRepository.save(Appeal.builder()
                .customerName("Daniel Okoye")
                .subject("Bus lane PCN-9902 - signage obscured")
                .message("The bus lane sign was hidden behind an overgrown tree on the day of the fine.")
                .submittedAt(now.minusDays(12))
                .build());

        Appeal a5 = appealRepository.save(Appeal.builder()
                .customerName("Helen Brackley")
                .subject("Blue badge application rejected")
                .message("I would like to appeal the rejection and submit further medical evidence.")
                .submittedAt(now.minusDays(9))
                .build());

        Appeal a6 = appealRepository.save(Appeal.builder()
                .customerName("Marcus Adeyemi")
                .subject("Noise complaint - no follow-up from officer")
                .message("Reported in March, never heard back. Requesting the case be reopened.")
                .submittedAt(now.minusDays(30))
                .build());

        log.info("Seeded {} appeals into internet_db", appealRepository.count());

        // --- intranet_db: only 3-6 are pre-synced. 1 and 2 are left for the sync job. ---

        // OPEN - staff have it, nobody has replied yet
        intranetAppealRepository.save(IntranetAppeal.builder()
                .id(a3.getId())
                .customerName(a3.getCustomerName())
                .subject(a3.getSubject())
                .message(a3.getMessage())
                .submittedAt(a3.getSubmittedAt())
                .status(IntranetAppeal.AppealStatus.OPEN)
                .build());

        // AWAITING_CUSTOMER, responded 8 days ago -> SHOULD auto-close
        intranetAppealRepository.save(IntranetAppeal.builder()
                .id(a4.getId())
                .customerName(a4.getCustomerName())
                .subject(a4.getSubject())
                .message(a4.getMessage())
                .submittedAt(a4.getSubmittedAt())
                .status(IntranetAppeal.AppealStatus.AWAITING_CUSTOMER)
                .officerResponse("We reviewed the location. Please send the photo you mention.")
                .respondedAt(now.minusDays(8))
                .build());

        // AWAITING_CUSTOMER, responded 6 days ago -> SHOULD NOT auto-close
        intranetAppealRepository.save(IntranetAppeal.builder()
                .id(a5.getId())
                .customerName(a5.getCustomerName())
                .subject(a5.getSubject())
                .message(a5.getMessage())
                .submittedAt(a5.getSubmittedAt())
                .status(IntranetAppeal.AppealStatus.AWAITING_CUSTOMER)
                .officerResponse("Please upload the additional medical evidence via the portal.")
                .respondedAt(now.minusDays(6))
                .build());

        // Already CLOSED -> must be left alone
        intranetAppealRepository.save(IntranetAppeal.builder()
                .id(a6.getId())
                .customerName(a6.getCustomerName())
                .subject(a6.getSubject())
                .message(a6.getMessage())
                .submittedAt(a6.getSubmittedAt())
                .status(IntranetAppeal.AppealStatus.CLOSED)
                .officerResponse("Case reopened and passed to the environmental health team.")
                .respondedAt(now.minusDays(25))
                .closedAt(now.minusDays(18))
                .closeReason("resolved by officer")
                .build());

        log.info("Seeded {} appeals into intranet_db (appeals {} and {} left for the sync job)",
                intranetAppealRepository.count(), a1.getId(), a2.getId());
    }
}
