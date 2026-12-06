package com.fsm.api.service;

import com.fsm.api.dto.CreateJobCommand;
import com.fsm.api.dto.JobView;
import com.fsm.api.entity.Job;
import com.fsm.api.entity.JobStatus;
import com.fsm.api.repository.JobRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultJobServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:15:30Z");

    @Mock
    private JobRepository jobs;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private DefaultJobService service;

    @BeforeEach
    void setUp() {
        service = new DefaultJobService(jobs, clock);
    }

    @Test
    void createSavesNewJobInDraftStateWithClockTimestamp() {
        when(jobs.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobView created = service.create(new CreateJobCommand("Replace HVAC filter", "Ground floor unit"));

        ArgumentCaptor<Job> saved = ArgumentCaptor.forClass(Job.class);
        verify(jobs).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(JobStatus.DRAFT);
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getValue().getTitle()).isEqualTo("Replace HVAC filter");
        assertThat(saved.getValue().getDescription()).isEqualTo("Ground floor unit");

        assertThat(created.status()).isEqualTo(JobStatus.DRAFT);
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.title()).isEqualTo("Replace HVAC filter");
        assertThat(created.description()).isEqualTo("Ground floor unit");
    }

    @Test
    void createAcceptsMissingDescription() {
        when(jobs.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobView created = service.create(new CreateJobCommand("Site survey", null));

        assertThat(created.description()).isNull();
        assertThat(created.status()).isEqualTo(JobStatus.DRAFT);
    }

    @Test
    void createRejectsNullTitle() {
        assertThatThrownBy(() -> service.create(new CreateJobCommand(null, "x")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("title is required");
        verifyNoInteractions(jobs);
    }

    @Test
    void createRejectsBlankTitle() {
        assertThatThrownBy(() -> service.create(new CreateJobCommand("   ", "x")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("title is required");
        verifyNoInteractions(jobs);
    }

    @Test
    void createRejectsTitleLongerThanColumn() {
        String tooLong = "a".repeat(DefaultJobService.TITLE_MAX_LENGTH + 1);

        assertThatThrownBy(() -> service.create(new CreateJobCommand(tooLong, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("title must be at most 255 characters");
        verifyNoInteractions(jobs);
    }

    @Test
    void createAcceptsTitleAtColumnLimit() {
        String atLimit = "a".repeat(DefaultJobService.TITLE_MAX_LENGTH);
        when(jobs.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobView created = service.create(new CreateJobCommand(atLimit, null));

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
}
