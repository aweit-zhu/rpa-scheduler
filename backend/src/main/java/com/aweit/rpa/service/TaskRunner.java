package com.aweit.rpa.service;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.aweit.rpa.config.RpaProperties;
import com.aweit.rpa.domain.RobotType;
import com.aweit.rpa.domain.RpaTask;
import com.aweit.rpa.domain.RunStatus;
import com.aweit.rpa.domain.RunTrigger;
import com.aweit.rpa.domain.TaskRun;
import com.aweit.rpa.repository.RpaTaskRepository;
import com.aweit.rpa.repository.TaskRunRepository;
import com.aweit.rpa.robot.Robot;
import com.aweit.rpa.robot.RobotResult;
import com.aweit.rpa.robot.RobotSession;

/** 執行任務：建立執行紀錄、在背景開瀏覽器跑機器人，失敗時依設定重試，每一步都寫進紀錄 */
@Service
public class TaskRunner {

    private static final Logger log = LoggerFactory.getLogger(TaskRunner.class);
    private static final long RETRY_DELAY_MS = 3_000;

    private final Map<RobotType, Robot> robots = new EnumMap<>(RobotType.class);
    private final Set<Long> runningTaskIds = ConcurrentHashMap.newKeySet();
    private final RpaTaskRepository taskRepository;
    private final TaskRunRepository runRepository;
    private final ThreadPoolTaskExecutor robotExecutor;
    private final RpaProperties properties;

    public TaskRunner(List<Robot> robotList, RpaTaskRepository taskRepository, TaskRunRepository runRepository,
            ThreadPoolTaskExecutor robotExecutor, RpaProperties properties) {
        robotList.forEach(r -> robots.put(r.type(), r));
        this.taskRepository = taskRepository;
        this.runRepository = runRepository;
        this.robotExecutor = robotExecutor;
        this.properties = properties;
    }

    /** 建立一筆執行紀錄並在背景開始執行，立即回傳（狀態為 RUNNING） */
    public TaskRun start(Long taskId, RunTrigger trigger) {
        RpaTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到任務 " + taskId));
        if (!runningTaskIds.add(taskId)) {
            throw new TaskAlreadyRunningException(task.getName());
        }
        try {
            TaskRun run = runRepository.save(new TaskRun(task, trigger));
            Long runId = run.getId();
            robotExecutor.execute(() -> execute(runId));
            return run;
        } catch (RuntimeException e) {
            runningTaskIds.remove(taskId);
            throw e;
        }
    }

    public boolean isRunning(Long taskId) {
        return runningTaskIds.contains(taskId);
    }

    private void execute(Long runId) {
        TaskRun run = runRepository.findById(runId).orElseThrow();
        RpaTask task = run.getTask();
        try {
            Robot robot = robots.get(task.getRobotType());
            if (robot == null) {
                throw new IllegalStateException("沒有對應的機器人：" + task.getRobotType());
            }
            int maxAttempts = task.getMaxRetries() + 1;
            Exception lastError = null;

            for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                run.setAttempts(attempt);
                appendLog(run, "──── 第 %d 次執行（最多 %d 次）────".formatted(attempt, maxAttempts));
                Path screenshot = properties.screenshotDir().resolve("run-%d-%d.png".formatted(runId, attempt));

                try (RobotSession session = new RobotSession(properties, line -> appendLog(run, line))) {
                    try {
                        RobotResult result = robot.run(task, session, runId);
                        session.screenshot(screenshot);
                        run.setScreenshotFile(screenshot.getFileName().toString());
                        run.setRecordsProcessed(result.recordsProcessed());
                        run.setRecordsImported(result.recordsImported());
                        session.log("✔ 完成：" + result.message());
                        run.finish(RunStatus.SUCCESS, result.message());
                        runRepository.save(run);
                        return;
                    } catch (Exception e) {
                        lastError = e;
                        session.log("✘ 失敗：" + firstLine(e));
                        session.screenshot(screenshot);
                        run.setScreenshotFile(screenshot.getFileName().toString());
                    }
                } catch (Exception e) {
                    // 瀏覽器啟動或關閉失敗
                    lastError = e;
                    appendLog(run, "✘ 瀏覽器發生錯誤：" + firstLine(e));
                }

                if (attempt < maxAttempts) {
                    appendLog(run, "%d 秒後重試".formatted(RETRY_DELAY_MS / 1000));
                    Thread.sleep(RETRY_DELAY_MS);
                }
            }
            run.finish(RunStatus.FAILED, firstLine(lastError));
            runRepository.save(run);
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("任務執行發生未預期的錯誤 runId={}", runId, e);
            run.finish(RunStatus.FAILED, "未預期的錯誤：" + firstLine(e));
            runRepository.save(run);
        } finally {
            runningTaskIds.remove(task.getId());
        }
    }

    private void appendLog(TaskRun run, String line) {
        run.appendLog(line);
        runRepository.save(run);
    }

    /** Playwright 的錯誤訊息很長，只保留第一行給使用者看 */
    private static String firstLine(Throwable e) {
        if (e == null) {
            return "未知錯誤";
        }
        String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        String first = msg.lines().findFirst().orElse(msg).trim();
        return first.length() > 300 ? first.substring(0, 300) + "…" : first;
    }
}
