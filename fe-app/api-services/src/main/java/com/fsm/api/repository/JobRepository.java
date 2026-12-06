package com.fsm.api.repository;

import com.fsm.api.entity.Job;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findAllByOrderByIdAsc();
}
