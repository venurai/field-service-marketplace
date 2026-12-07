package com.fsm.api.service;

import com.fsm.api.common.JobConcurrentModificationException;
import com.fsm.api.common.ProblemResponse.FieldViolation;
import com.fsm.api.common.ValidationFailedException;
import com.fsm.api.dto.CreateJobCommand;
import com.fsm.api.dto.JobView;
import com.fsm.api.dto.TransitionJobCommand;
import com.fsm.api.entity.Job;
import com.fsm.api.entity.JobStatus;
import com.fsm.api.entity.JobStatusHistory;
import com.fsm.api.repository.JobRepository;
import com.fsm.api.repository.JobStatusHistoryRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.fsm.api.entity.JobStatus.ASSIGNED;
import static com.fsm.api.entity.JobStatus.DRAFT;
import static com.fsm.api.entity.JobStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultJobServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:15:30Z");
    private static final long NEW_JOB_ID = 7L;
    private static final long EXISTING_JOB_ID = 42L;

    @Mock
    private JobRepository jobs;

    @Mock
    private JobStatusHistoryRepository history;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private DefaultJobService service;

    @BeforeEach
    void setUp() {
        service = new DefaultJobService(jobs, history, clock);
    }

    @Test
    void createSavesNewJobInDraftStateWithClockTimestamp() {
        savingAssignsId(NEW_JOB_ID);

        JobView created = service.create(new CreateJobCommand("Replace HVAC filter", "Ground floor unit", 3L));

        ArgumentCaptor<Job> saved = ArgumentCaptor.forClass(Job.class);
        verify(jobs).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(JobStatus.DRAFT);
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getValue().getTitle()).isEqualTo("Replace HVAC filter");
        assertThat(saved.getValue().getDescription()).isEqualTo("Ground floor unit");

        assertThat(created.id()).isEqualTo(NEW_JOB_ID);
        assertThat(created.status()).isEqualTo(JobStatus.DRAFT);
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.title()).isEqualTo("Replace HVAC filter");
        assertThat(created.description()).isEqualTo("Ground floor unit");
    }

    @Test
    void createWritesExactlyOneCreationHistoryRow() {
        savingAssignsId(NEW_JOB_ID);

        service.create(new CreateJobCommand("Site survey", null, 3L));

        ArgumentCaptor<JobStatusHistory> rows = ArgumentCaptor.forClass(JobStatusHistory.class);
        verify(history, times(1)).saveAndFlush(rows.capture());
        JobStatusHistory row = rows.getValue();
        assertThat(row.getJobId()).isEqualTo(NEW_JOB_ID);
        assertThat(row.getOldStatus()).isNull();
        assertThat(row.getNewStatus()).isEqualTo(DRAFT);
        assertThat(row.getActorUserId()).isEqualTo(3L);
        assertThat(row.getReason()).isNull();
        assertThat(row.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void createHistoryRowUsesSameInstantAsJobCreatedAt() {
        savingAssignsId(NEW_JOB_ID);

        service.create(new CreateJobCommand("Site survey", null, null));

        ArgumentCaptor<Job> saved = ArgumentCaptor.forClass(Job.class);
        verify(jobs).save(saved.capture());
        ArgumentCaptor<JobStatusHistory> rows = ArgumentCaptor.forClass(JobStatusHistory.class);
        verify(history).saveAndFlush(rows.capture());
        assertThat(rows.getValue().getCreatedAt()).isEqualTo(saved.getValue().getCreatedAt());
        assertThat(rows.getValue().getCreatedAt()).isEqualTo(clock.instant());
        assertThat(rows.getValue().getActorUserId()).isNull();
    }

    @Test
    void createAcceptsMissingDescription() {
        savingAssignsId(NEW_JOB_ID);

        JobView created = service.create(new CreateJobCommand("Site survey", null, null));

        assertThat(created.description()).isNull();
        assertThat(created.status()).isEqualTo(JobStatus.DRAFT);
    }

    @Test
    void createRejectsNullCommand() {
        assertThatThrownBy(() -> service.create(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("command");
        verifyNoInteractions(jobs, history);
    }

    @Test
    void createRejectsNullTitleWithFieldError() {
        ValidationFailedException failure = catchThrowableOfType(
                () -> service.create(new CreateJobCommand(null, "x", null)), ValidationFailedException.class);

        assertThat(failure.getFieldErrors())
                .containsExactly(new FieldViolation("title", "title is required"));
        verifyNoInteractions(jobs, history);
    }

    @Test
    void createRejectsBlankTitleWithFieldError() {
        ValidationFailedException failure = catchThrowableOfType(
                () -> service.create(new CreateJobCommand("   ", "x", null)), ValidationFailedException.class);

        assertThat(failure.getFieldErrors())
                .containsExactly(new FieldViolation("title", "title is required"));
        verifyNoInteractions(jobs, history);
    }

    @Test
    void createRejectsTitleLongerThanColumnWithFieldError() {
        String tooLong = "a".repeat(DefaultJobService.TITLE_MAX_LENGTH + 1);

        ValidationFailedException failure = catchThrowableOfType(
                () -> service.create(new CreateJobCommand(tooLong, null, null)), ValidationFailedException.class);

        assertThat(failure.getFieldErrors())
                .containsExactly(new FieldViolation("title", "title must be at most 255 characters"));
        verifyNoInteractions(jobs, history);
    }

    @Test
    void createAcceptsTitleAtColumnLimit() {
        String atLimit = "a".repeat(DefaultJobService.TITLE_MAX_LENGTH);
        savingAssignsId(NEW_JOB_ID);

        JobView created = service.create(new CreateJobCommand(atLimit, null, null));

        assertThat(created.title()).hasSize(DefaultJobService.TITLE_MAX_LENGTH);
    }

    @Test
    void findByIdReturnsMappedViewWhenJobExists() {
        Job job = new Job("Install router", "Second floor", JobStatus.OPEN, NOW);
        ReflectionTestUtils.setField(job, "id", 42L);
        when(jobs.findById(42L)).thenReturn(Optional.of(job));

        Optional<JobView> found = service.findById(42L);

        assertThat(found).contains(new JobView(42L, "Install router", "Second floor", JobStatus.OPEN, NOW));
    }

    @Test
    void findByIdReturnsEmptyWhenJobDoesNotExist() {
        when(jobs.findById(99L)).thenReturn(Optional.empty());

        assertThat(service.findById(99L)).isEmpty();
    }

    @Test
    void findByIdRejectsNullId() {
        assertThatThrownBy(() -> service.findById(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("id is required");
        verifyNoInteractions(jobs);
    }

    @Test
    void listMapsEveryJobInRepositoryOrder() {
        Job first = new Job("First", null, JobStatus.DRAFT, NOW);
        ReflectionTestUtils.setField(first, "id", 1L);
        Job second = new Job("Second", "details", JobStatus.CANCELLED, NOW.plusSeconds(60));
        ReflectionTestUtils.setField(second, "id", 2L);
        when(jobs.findAllByOrderByIdAsc()).thenReturn(List.of(first, second));

        List<JobView> listed = service.list();

        assertThat(listed).containsExactly(
                new JobView(1L, "First", null, JobStatus.DRAFT, NOW),
                new JobView(2L, "Second", "details", JobStatus.CANCELLED, NOW.plusSeconds(60)));
    }

    @Test
    void listReturnsEmptyListWhenNoJobs() {
        when(jobs.findAllByOrderByIdAsc()).thenReturn(List.of());

        assertThat(service.list()).isEmpty();
    }

    @Test
    void transitionSavesJobBeforeWritingHistoryRow() {
        Job job = persistedJob(OPEN);
        when(jobs.findById(EXISTING_JOB_ID)).thenReturn(Optional.of(job));

        JobView view = service.transition(new TransitionJobCommand(EXISTING_JOB_ID, ASSIGNED, 3L, "Engineer chosen"));

        InOrder inOrder = inOrder(jobs, history);
        inOrder.verify(jobs).saveAndFlush(job);
        ArgumentCaptor<JobStatusHistory> rows = ArgumentCaptor.forClass(JobStatusHistory.class);
        inOrder.verify(history).saveAndFlush(rows.capture());

        JobStatusHistory row = rows.getValue();
        assertThat(row.getJobId()).isEqualTo(EXISTING_JOB_ID);
        assertThat(row.getOldStatus()).isEqualTo(OPEN);
        assertThat(row.getNewStatus()).isEqualTo(ASSIGNED);
        assertThat(row.getActorUserId()).isEqualTo(3L);
        assertThat(row.getReason()).isEqualTo("Engineer chosen");
        assertThat(row.getCreatedAt()).isEqualTo(NOW);

        assertThat(job.getStatus()).isEqualTo(ASSIGNED);
        assertThat(view.status()).isEqualTo(ASSIGNED);
        assertThat(view.id()).isEqualTo(EXISTING_JOB_ID);
    }

    @Test
    void transitionWithoutActorOrReasonWritesNullColumns() {
        Job job = persistedJob(DRAFT);
        when(jobs.findById(EXISTING_JOB_ID)).thenReturn(Optional.of(job));

        service.transition(new TransitionJobCommand(EXISTING_JOB_ID, OPEN, null, null));

        ArgumentCaptor<JobStatusHistory> rows = ArgumentCaptor.forClass(JobStatusHistory.class);
        verify(history).saveAndFlush(rows.capture());
        assertThat(rows.getValue().getActorUserId()).isNull();
        assertThat(rows.getValue().getReason()).isNull();
        assertThat(rows.getValue().getOldStatus()).isEqualTo(DRAFT);
        assertThat(rows.getValue().getNewStatus()).isEqualTo(OPEN);
    }

    @Test
    void transitionAcceptsReasonAtColumnLimit() {
        String atLimit = "r".repeat(DefaultJobService.REASON_MAX_LENGTH);
        Job job = persistedJob(OPEN);
        when(jobs.findById(EXISTING_JOB_ID)).thenReturn(Optional.of(job));

        service.transition(new TransitionJobCommand(EXISTING_JOB_ID, ASSIGNED, null, atLimit));

        ArgumentCaptor<JobStatusHistory> rows = ArgumentCaptor.forClass(JobStatusHistory.class);
        verify(history).saveAndFlush(rows.capture());
        assertThat(rows.getValue().getReason()).hasSize(DefaultJobService.REASON_MAX_LENGTH);
    }

    @ParameterizedTest
    @CsvSource({
            // self-transitions
            "OPEN,OPEN",
            "IN_PROGRESS,IN_PROGRESS",
            // from terminal states
            "COMPLETED,OPEN",
            "CANCELLED,DRAFT",
            "EXPIRED,OPEN",
            "DISPUTED,IN_PROGRESS",
            // not an edge in spec 2.3
            "DRAFT,ASSIGNED",
            "OPEN,COMPLETED",
            "IN_PROGRESS,ASSIGNED",
            "COMPLETION_PENDING,CANCELLED",
            // into DRAFT (only creation may do this)
            "OPEN,DRAFT"
    })
    void invalidTransitionIsRejectedBeforeAnyWrite(JobStatus from, JobStatus target) {
        Job job = persistedJob(from);
        when(jobs.findById(EXISTING_JOB_ID)).thenReturn(Optional.of(job));

        InvalidJobTransitionException failure = catchThrowableOfType(
                () -> service.transition(new TransitionJobCommand(EXISTING_JOB_ID, target, 3L, null)),
                InvalidJobTransitionException.class);

        assertThat(failure.getFrom()).isEqualTo(from);
        assertThat(failure.getTo()).isEqualTo(target);
        assertThat(job.getStatus()).isEqualTo(from);
        verify(jobs, never()).saveAndFlush(any(Job.class));
        verifyNoInteractions(history);
    }

    @Test
    void transitionForMissingJobThrowsNotFoundWithoutWriting() {
        when(jobs.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.transition(new TransitionJobCommand(99L, OPEN, null, null)))
                .isInstanceOf(JobNotFoundException.class)
                .hasMessage("Job 99 was not found.");
        verify(jobs, never()).saveAndFlush(any(Job.class));
        verifyNoInteractions(history);
    }

    @Test
    void transitionVersionConflictThrowsConcurrentModificationWithoutHistory() {
        Job job = persistedJob(OPEN);
        when(jobs.findById(EXISTING_JOB_ID)).thenReturn(Optional.of(job));
        when(jobs.saveAndFlush(any(Job.class)))
                .thenThrow(new ObjectOptimisticLockingFailureException(Job.class, EXISTING_JOB_ID));

        assertThatThrownBy(() -> service.transition(new TransitionJobCommand(EXISTING_JOB_ID, ASSIGNED, 3L, null)))
                .isInstanceOf(JobConcurrentModificationException.class)
                .hasMessageContaining("42");
        verifyNoInteractions(history);
    }

    @Test
    void transitionRejectsReasonLongerThanColumnWithoutAnyWrite() {
        String tooLong = "r".repeat(DefaultJobService.REASON_MAX_LENGTH + 1);

        ValidationFailedException failure = catchThrowableOfType(
                () -> service.transition(new TransitionJobCommand(EXISTING_JOB_ID, OPEN, null, tooLong)),
                ValidationFailedException.class);

        assertThat(failure.getFieldErrors())
                .containsExactly(new FieldViolation("reason", "reason must be at most 255 characters"));
        verifyNoInteractions(jobs, history);
    }

    @Test
    void transitionRejectsNullCommand() {
        assertThatThrownBy(() -> service.transition(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("command");
        verifyNoInteractions(jobs, history);
    }

    @Test
    void transitionRejectsNullJobId() {
        assertThatThrownBy(() -> service.transition(new TransitionJobCommand(null, OPEN, null, null)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("jobId");
        verifyNoInteractions(jobs, history);
    }

    @Test
    void transitionRejectsNullTarget() {
        assertThatThrownBy(() -> service.transition(new TransitionJobCommand(EXISTING_JOB_ID, null, null, null)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target");
        verifyNoInteractions(jobs, history);
    }

    /** Makes the mocked save behave like the database: the new entity gets an id. */
    private void savingAssignsId(long id) {
        when(jobs.save(any(Job.class))).thenAnswer(invocation -> {
            Job job = invocation.getArgument(0);
            ReflectionTestUtils.setField(job, "id", id);
            return job;
        });
    }

    private static Job persistedJob(JobStatus status) {
        Job job = new Job("Install router", null, status, NOW.minusSeconds(3600));
        ReflectionTestUtils.setField(job, "id", EXISTING_JOB_ID);
        return job;
    }
}
