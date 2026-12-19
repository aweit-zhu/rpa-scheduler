package com.aweit.rpa.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.aweit.rpa.domain.RobotType;
import com.aweit.rpa.domain.RpaTask;
import com.aweit.rpa.domain.RunStatus;
import com.aweit.rpa.domain.RunTrigger;
import com.aweit.rpa.domain.SupplierOrder;
import com.aweit.rpa.domain.TaskRun;

/** API 回傳的資料格式；不直接回傳 Entity，避免把密碼等欄位送到前端 */
public final class Views {

    private Views() {
    }

    public record TaskView(Long id, String name, String description, RobotType robotType, String robotLabel,
            String targetUrl, String cron, boolean enabled, int maxRetries, int manualMinutesPerRun,
            boolean running, Instant nextRunAt, RunView lastRun) {

        static TaskView of(RpaTask t, boolean running, Instant nextRunAt, TaskRun lastRun) {
            return new TaskView(t.getId(), t.getName(), t.getDescription(), t.getRobotType(),
                    t.getRobotType().getLabel(), t.getTargetUrl(), t.getCron(), t.isEnabled(), t.getMaxRetries(),
                    t.getManualMinutesPerRun(), running, nextRunAt, lastRun == null ? null : RunView.of(lastRun));
        }
    }

    public record RunView(Long id, Long taskId, String taskName, RunTrigger trigger, RunStatus status, int attempts,
            Instant startedAt, Instant finishedAt, Long durationMs, Integer recordsProcessed,
            Integer recordsImported, String message, boolean hasScreenshot) {

        static RunView of(TaskRun r) {
            return new RunView(r.getId(), r.getTask().getId(), r.getTask().getName(), r.getRunTrigger(),
                    r.getStatus(), r.getAttempts(), r.getStartedAt(), r.getFinishedAt(), r.getDurationMs(),
                    r.getRecordsProcessed(), r.getRecordsImported(), r.getMessage(), r.getScreenshotFile() != null);
        }
    }

    public record RunDetail(RunView run, String log) {

        static RunDetail of(TaskRun r) {
            return new RunDetail(RunView.of(r), r.getLog());
        }
    }

    public record OrderView(Long id, String orderNo, LocalDate orderDate, String item, int quantity,
            BigDecimal amount, LocalDate dueDate, Instant importedAt, Long runId) {

        static OrderView of(SupplierOrder o) {
            return new OrderView(o.getId(), o.getOrderNo(), o.getOrderDate(), o.getItem(), o.getQuantity(),
                    o.getAmount(), o.getDueDate(), o.getImportedAt(), o.getRunId());
        }
    }

    public record DashboardView(long totalRuns, long successRuns, long failedRuns, double successRate,
            long runsToday, long importedOrders, long savedMinutes, long activeTasks) {
    }
}
