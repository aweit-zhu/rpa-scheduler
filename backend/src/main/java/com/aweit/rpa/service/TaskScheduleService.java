package com.aweit.rpa.service;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import com.aweit.rpa.config.RpaProperties;
import com.aweit.rpa.domain.RpaTask;
import com.aweit.rpa.domain.RunTrigger;
import com.aweit.rpa.repository.RpaTaskRepository;

/** 依每個任務的 cron 動態排程；在畫面上修改 cron 或停用時，立即重新排程，不必重啟 */
@Service
public class TaskScheduleService {

    private static final Logger log = LoggerFactory.getLogger(TaskScheduleService.class);

    private final Map<Long, ScheduledFuture<?>> scheduled = new ConcurrentHashMap<>();
    private final ThreadPoolTaskScheduler scheduler;
    private final TaskRunner taskRunner;
    private final RpaTaskRepository taskRepository;
    private final RpaProperties properties;

    public TaskScheduleService(ThreadPoolTaskScheduler scheduler, TaskRunner taskRunner,
            RpaTaskRepository taskRepository, RpaProperties properties) {
        this.scheduler = scheduler;
        this.taskRunner = taskRunner;
        this.taskRepository = taskRepository;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void scheduleAll() {
        taskRepository.findAll().forEach(this::reschedule);
        log.info("已排程 {} 個任務", scheduled.size());
    }

    public void reschedule(RpaTask task) {
        ScheduledFuture<?> previous = scheduled.remove(task.getId());
        if (previous != null) {
            previous.cancel(false);
        }
        if (!task.isEnabled()) {
            return;
        }
        Long taskId = task.getId();
        ScheduledFuture<?> future = scheduler.schedule(() -> trigger(taskId),
                new CronTrigger(task.getCron(), properties.zone()));
        scheduled.put(taskId, future);
    }

    public Instant nextRunAt(RpaTask task) {
        if (!task.isEnabled()) {
            return null;
        }
        ZonedDateTime next = CronExpression.parse(task.getCron()).next(ZonedDateTime.now(properties.zone()));
        return next == null ? null : next.toInstant();
    }

    private void trigger(Long taskId) {
        try {
            taskRunner.start(taskId, RunTrigger.SCHEDULED);
        } catch (TaskAlreadyRunningException e) {
            log.info("略過這次排程：{}", e.getMessage());
        } catch (Exception e) {
            log.error("排程觸發失敗 taskId={}", taskId, e);
        }
    }
}
