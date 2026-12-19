package com.aweit.rpa.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aweit.rpa.domain.RunStatus;
import com.aweit.rpa.domain.TaskRun;

public interface TaskRunRepository extends JpaRepository<TaskRun, Long> {

    List<TaskRun> findAllByOrderByIdDesc(Pageable pageable);

    List<TaskRun> findByTaskIdOrderByIdDesc(Long taskId, Pageable pageable);

    Optional<TaskRun> findFirstByTaskIdOrderByIdDesc(Long taskId);

    boolean existsByTaskIdAndStatus(Long taskId, RunStatus status);

    long countByStatus(RunStatus status);

    long countByStartedAtAfter(Instant since);

    /** 成功執行所省下的人工分鐘數 */
    @Query("select coalesce(sum(r.task.manualMinutesPerRun), 0) from TaskRun r where r.status = :status")
    long sumManualMinutes(@Param("status") RunStatus status);
}
