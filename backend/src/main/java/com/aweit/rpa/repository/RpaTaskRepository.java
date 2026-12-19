package com.aweit.rpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aweit.rpa.domain.RpaTask;

public interface RpaTaskRepository extends JpaRepository<RpaTask, Long> {
}
