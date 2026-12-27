package test;

import com.company.MiniBankByUsingSpring.transaction.entity.IdempotencyRecord;
import com.company.MiniBankByUsingSpring.transaction.entity.IdempotencyStatus;
import com.company.MiniBankByUsingSpring.transaction.exception.IdempotencyConflictException;
import com.company.MiniBankByUsingSpring.transaction.repository.IdempotencyRecordRepository;
import com.company.MiniBankByUsingSpring.transaction.service.impl.IdempotencyServiceImpl;
import com.company.MiniBankByUsingSpring.transaction.service.inter.IdempotencyResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    @Mock
    private IdempotencyRecordRepository repository;

    @InjectMocks
    private IdempotencyServiceImpl idempotencyService;

    @Test
    void tryAcquireLock_ShouldInsertInProgressRecord_WhenKeyIsFresh() {
        when(repository.findByIdempotencyKeyAndUsername("key-1", "john_doe"))
                .thenReturn(Optional.empty());

        IdempotencyResult result = idempotencyService.tryAcquireLock(
                "key-1", "john_doe", "/transfer-process", "hash-abc");

        assertFalse(result.replayed());
        ArgumentCaptor<IdempotencyRecord> captor = ArgumentCaptor.forClass(IdempotencyRecord.class);
        verify(repository).saveAndFlush(captor.capture());
        assertEquals(IdempotencyStatus.IN_PROGRESS, captor.getValue().getStatus());
        assertEquals("key-1", captor.getValue().getIdempotencyKey());
        assertEquals("john_doe", captor.getValue().getUsername());
        assertEquals("hash-abc", captor.getValue().getRequestHash());
    }

    @Test
    void tryAcquireLock_ShouldReturnReplayed_WhenKeyAlreadyCompletedWithSamePayload() {
        IdempotencyRecord completed = new IdempotencyRecord();
        completed.setIdempotencyKey("key-1");
        completed.setUsername("john_doe");
        completed.setRequestHash("hash-abc");
        completed.setStatus(IdempotencyStatus.COMPLETED);
        completed.setResponseStatus(200);
        completed.setResponseMessage("The transfer process has been successfully completed.");
        completed.setExpiresAt(LocalDateTime.now().plusHours(10));

        when(repository.findByIdempotencyKeyAndUsername("key-1", "john_doe"))
                .thenReturn(Optional.of(completed));

        IdempotencyResult result = idempotencyService.tryAcquireLock(
                "key-1", "john_doe", "/transfer-process", "hash-abc");

        assertTrue(result.replayed());
        assertEquals(200, result.responseStatus());
        assertEquals("The transfer process has been successfully completed.", result.responseMessage());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void tryAcquireLock_ShouldThrowConflict_WhenSameKeyUsedWithDifferentPayload() {
        IdempotencyRecord completed = new IdempotencyRecord();
        completed.setRequestHash("hash-original");
        completed.setStatus(IdempotencyStatus.COMPLETED);
        completed.setExpiresAt(LocalDateTime.now().plusHours(10));

        when(repository.findByIdempotencyKeyAndUsername("key-1", "john_doe"))
                .thenReturn(Optional.of(completed));

        IdempotencyConflictException ex = assertThrows(IdempotencyConflictException.class,
                () -> idempotencyService.tryAcquireLock("key-1", "john_doe", "/transfer-process", "hash-different"));

        assertTrue(ex.getMessage().contains("different request payload"));
    }

    @Test
    void tryAcquireLock_ShouldThrowConflict_WhenRequestIsStillInProgress() {
        IdempotencyRecord inProgress = new IdempotencyRecord();
        inProgress.setRequestHash("hash-abc");
        inProgress.setStatus(IdempotencyStatus.IN_PROGRESS);
        inProgress.setExpiresAt(LocalDateTime.now().plusHours(10));

        when(repository.findByIdempotencyKeyAndUsername("key-1", "john_doe"))
                .thenReturn(Optional.of(inProgress));

        IdempotencyConflictException ex = assertThrows(IdempotencyConflictException.class,
                () -> idempotencyService.tryAcquireLock("key-1", "john_doe", "/transfer-process", "hash-abc"));

        assertTrue(ex.getMessage().contains("already in progress"));
    }

    @Test
    void tryAcquireLock_ShouldDeleteAndReacquire_WhenExistingRecordExpired() {
        IdempotencyRecord expired = new IdempotencyRecord();
        expired.setRequestHash("old-hash");
        expired.setStatus(IdempotencyStatus.COMPLETED);
        expired.setExpiresAt(LocalDateTime.now().minusMinutes(5));

        when(repository.findByIdempotencyKeyAndUsername("key-1", "john_doe"))
                .thenReturn(Optional.of(expired));

        IdempotencyResult result = idempotencyService.tryAcquireLock(
                "key-1", "john_doe", "/transfer-process", "new-hash");

        assertFalse(result.replayed());
        verify(repository).delete(expired);
        verify(repository).flush();
        verify(repository).saveAndFlush(any(IdempotencyRecord.class));
    }

    @Test
    void computeRequestHash_ShouldNormalizeBigDecimalScaleAndDifferOnPayloadChange() {
        String hash1 = idempotencyService.computeRequestHash("/transfer-process", "FROM", "TO", new BigDecimal("100.0"), "Rent");
        String hash2 = idempotencyService.computeRequestHash("/transfer-process", "FROM", "TO", new BigDecimal("100.00"), "Rent");
        String hash3 = idempotencyService.computeRequestHash("/transfer-process", "FROM", "TO", new BigDecimal("101.00"), "Rent");

        assertEquals(64, hash1.length());
        assertEquals(hash1, hash2);
        assertNotEquals(hash1, hash3);
    }

    @Test
    void markCompletedAndReleaseLock_ShouldUpdateAndDeleteRecords() {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setStatus(IdempotencyStatus.IN_PROGRESS);
        when(repository.findByIdempotencyKeyAndUsername("key-1", "john_doe"))
                .thenReturn(Optional.of(record));

        idempotencyService.markCompleted("key-1", "john_doe", 200, "Done");
        assertEquals(IdempotencyStatus.COMPLETED, record.getStatus());
        assertEquals(200, record.getResponseStatus());
        assertEquals("Done", record.getResponseMessage());
        verify(repository).save(record);

        idempotencyService.releaseLock("key-1", "john_doe");
        verify(repository).deleteByIdempotencyKeyAndUsername("key-1", "john_doe");
    }
}
