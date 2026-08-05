package com.council.appeal.service;

import com.council.appeal.internet.entity.Appeal;
import com.council.appeal.internet.repository.AppealRepository;
import com.council.appeal.intranet.entity.IntranetAppeal;
import com.council.appeal.intranet.repository.IntranetAppealRepository;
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
class AppealSyncServiceTest {

    @Mock
    private AppealRepository appealRepository;

    @Mock
    private IntranetAppealRepository intranetAppealRepository;

    @InjectMocks
    private AppealSyncService appealSyncService;

    @Test
    void syncNewAppeals_shouldCopyOnlyNewAppeals() {
        // Given: 3 appeals in internet_db, 2 already synced
        Appeal appeal1 = Appeal.builder()
                .id(1L)
                .customerName("Customer 1")
                .subject("Subject 1")
                .message("Message 1")
                .submittedAt(LocalDateTime.now())
                .build();

        Appeal appeal2 = Appeal.builder()
                .id(2L)
                .customerName("Customer 2")
                .subject("Subject 2")
                .message("Message 2")
                .submittedAt(LocalDateTime.now())
                .build();

        Appeal appeal3 = Appeal.builder()
                .id(3L)
                .customerName("Customer 3")
                .subject("Subject 3")
                .message("Message 3")
                .submittedAt(LocalDateTime.now())
                .build();

        when(appealRepository.findAll()).thenReturn(Arrays.asList(appeal1, appeal2, appeal3));
        
        // Appeals 1 and 2 are already synced
        when(intranetAppealRepository.existsById(1L)).thenReturn(true);
        when(intranetAppealRepository.existsById(2L)).thenReturn(true);
        when(intranetAppealRepository.existsById(3L)).thenReturn(false);

        when(intranetAppealRepository.save(any())).thenAnswer(i -> i.getArguments()[0]);

        // When
        int syncedCount = appealSyncService.syncNewAppeals();

        // Then
        assertEquals(1, syncedCount, "Should sync exactly 1 new appeal");
        
        verify(intranetAppealRepository, times(1)).save(argThat(appeal ->
            appeal.getId().equals(3L) &&
            appeal.getStatus() == IntranetAppeal.AppealStatus.OPEN &&
            appeal.getCustomerName().equals("Customer 3")
        ));
    }

    @Test
    void syncNewAppeals_isIdempotent_runningTwiceDoesNotDuplicate() {
        // Given
        Appeal appeal = Appeal.builder()
                .id(1L)
                .customerName("Customer")
                .subject("Subject")
                .message("Message")
                .submittedAt(LocalDateTime.now())
                .build();

        when(appealRepository.findAll()).thenReturn(List.of(appeal));
        when(intranetAppealRepository.existsById(1L)).thenReturn(true); // Already synced

        // When
        int syncedCount = appealSyncService.syncNewAppeals();

        // Then
        assertEquals(0, syncedCount);
        verify(intranetAppealRepository, never()).save(any());
    }
}
