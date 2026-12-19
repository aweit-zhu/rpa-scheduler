package com.aweit.rpa.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** 任務的一次執行紀錄 */
@Entity
@Table(name = "task_run")
public class TaskRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "task_id")
    private RpaTask task;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RunTrigger runTrigger;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RunStatus status;

    /** 第幾次嘗試（含重試） */
    private int attempts;

    private Instant startedAt;

    private Instant finishedAt;

    private Long durationMs;

    /** 這次讀到幾筆資料 */
    private Integer recordsProcessed;

    /** 實際新增幾筆（重複的不算） */
    private Integer recordsImported;

    @Column(length = 1000)
    private String message;

    /** 逐步執行紀錄，一行一個步驟 */
    @Column(length = 20000)
    private String log;

    private String screenshotFile;

    protected TaskRun() {
    }

    public TaskRun(RpaTask task, RunTrigger runTrigger) {
        this.task = task;
        this.runTrigger = runTrigger;
        this.status = RunStatus.RUNNING;
        this.startedAt = Instant.now();
        this.log = "";
    }

    public void appendLog(String line) {
        String next = log.isEmpty() ? line : log + "\n" + line;
        // 超過欄位長度時保留最新的內容
        log = next.length() > 20000 ? next.substring(next.length() - 20000) : next;
    }

    public void finish(RunStatus status, String message) {
        this.status = status;
        this.message = message != null && message.length() > 1000 ? message.substring(0, 1000) : message;
        this.finishedAt = Instant.now();
        this.durationMs = finishedAt.toEpochMilli() - startedAt.toEpochMilli();
    }

    public Long getId() {
        return id;
    }

    public RpaTask getTask() {
        return task;
    }

    public RunTrigger getRunTrigger() {
        return runTrigger;
    }

    public RunStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public Integer getRecordsProcessed() {
        return recordsProcessed;
    }

    public void setRecordsProcessed(Integer recordsProcessed) {
        this.recordsProcessed = recordsProcessed;
    }

    public Integer getRecordsImported() {
        return recordsImported;
    }

    public void setRecordsImported(Integer recordsImported) {
        this.recordsImported = recordsImported;
    }

    public String getMessage() {
        return message;
    }

    public String getLog() {
        return log;
    }

    public String getScreenshotFile() {
        return screenshotFile;
    }

    public void setScreenshotFile(String screenshotFile) {
        this.screenshotFile = screenshotFile;
    }
}
