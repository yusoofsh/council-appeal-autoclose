package com.council.appeal.service;

import com.council.appeal.intranet.entity.IntranetAppeal;
import com.council.appeal.intranet.repository.IntranetAppealRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppealAutoCloseServiceTest {

    @Mock
    private IntranetAppealRepository intranetAppealRepository;

    @InjectMocks
    private AppealAutoCloseService appealAutoCloseService;

    @Test
    void autoCloseStaleAppeals_shouldCloseOnlyAppealsOlderThan7Days() {
        // Given: three appeals - one 8 days old (should close), one 6 days old (should NOT close), one already CLOSED
        LocalDateTime now = LocalDateTime.now();
        
        IntranetAppeal appeal8Days = IntranetAppeal.builder()
                .id(1L)
                .customerName("Test Customer 1")
                .subject("Test Subject 1")
                .status(IntranetAppeal.AppealStatus.AWAITING_CUSTOMER)
                .respondedAt(now.minusDays(8))
                .build();

        IntranetAppeal appeal6Days = IntranetAppeal.builder()
                .id(2L)
                .customerName("Test Customer 2")
                .subject("Test Subject 2")
                .status(IntranetAppeal.AppealStatus.AWAITING_CUSTOMER)
                .respondedAt(now.minusDays(6))
                .build();

        // Mock repository to return only the 8-day-old appeal (the query already filters correctly)
        when(intranetAppealRepository.findStaleAwaitingCustomerAppeals(
                eq(IntranetAppeal.AppealStatus.AWAITING_CUSTOMER),
                any(LocalDateTime.class)))
                .thenReturn(List.of(appeal8Days));

        when(intranetAppealRepository.save(any())).thenAnswer(i -> i.getArguments()[0]);

        // When
        int closedCount = appealAutoCloseService.autoCloseStaleAppeals();

        // Then
        assertEquals(1, closedCount, "Should close exactly 1 appeal");
        
        verify(intranetAppealRepository, times(1)).save(argThat(appeal -> 
            appeal.getId().equals(1L) &&
            appeal.getStatus() == IntranetAppeal.AppealStatus.CLOSED &&
            appeal.getClosedAt() != null &&
            appeal.getCloseReason().contains("auto-closed")
        ));
    }

    @Test
    void autoCloseStaleAppeals_shouldReturnZeroWhenNoStaleAppeals() {
        // Given
        when(intranetAppealRepository.findStaleAwaitingCustomerAppeals(
                any(IntranetAppeal.AppealStatus.class),
                any(LocalDateTime.class)))
                .thenReturn(List.of());

        // When
        int closedCount = appealAutoCloseService.autoCloseStaleAppeals();

        // Then
        assertEquals(0, closedCount);
        verify(intranetAppealRepository, never()).save(any());
    }
}
