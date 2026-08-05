package com.council.appeal.intranet.repository;

import com.council.appeal.intranet.entity.IntranetAppeal;
import com.council.appeal.intranet.entity.IntranetAppeal.AppealStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IntranetAppealRepository extends JpaRepository<IntranetAppeal, Long> {

    List<IntranetAppeal> findByStatus(AppealStatus status);

    @Query("SELECT ia FROM IntranetAppeal ia WHERE ia.status = :status AND ia.respondedAt < :cutoffDate")
    List<IntranetAppeal> findStaleAwaitingCustomerAppeals(
            @Param("status") AppealStatus status,
            @Param("cutoffDate") LocalDateTime cutoffDate
    );
}
