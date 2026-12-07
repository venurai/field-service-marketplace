package com.fsm.api.repository;

import com.fsm.api.entity.JobStatusHistory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Only JobService may use this repository. Other domains read history through JobService. */
public interface JobStatusHistoryRepository extends JpaRepository<JobStatusHistory, Long> {

    List<JobStatusHistory> findAllByJobIdOrderByIdAsc(Long jobId);
}
