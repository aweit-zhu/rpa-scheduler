package com.aweit.rpa;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

import com.aweit.rpa.domain.RunStatus;
import com.aweit.rpa.domain.RunTrigger;
import com.aweit.rpa.domain.TaskRun;
import com.aweit.rpa.repository.SupplierOrderRepository;
import com.aweit.rpa.repository.TaskRunRepository;
import com.aweit.rpa.service.TaskRunner;

/**
 * 真的開瀏覽器，讓機器人操作內建的模擬供應商網站。
 * 需要瀏覽器，所以只在設定環境變數 RPA_E2E=true 時執行。
 */
@SpringBootTest(webEnvironment = WebEnvironment.DEFINED_PORT, properties = {
        "server.port=18080",
        "spring.datasource.url=jdbc:h2:mem:e2e;DB_CLOSE_DELAY=-1",
        "rpa.screenshot-dir=target/e2e-screenshots" })
@EnabledIfEnvironmentVariable(named = "RPA_E2E", matches = "true")
class RobotEndToEndTest {

    // DataInitializer 建立的示範任務
    private static final long ORDER_IMPORT_TASK = 1L;
    private static final long WRONG_PASSWORD_TASK = 3L;

    @Autowired
    TaskRunner taskRunner;

    @Autowired
    TaskRunRepository runRepository;

    @Autowired
    SupplierOrderRepository orderRepository;

    @Test
    void importsOrdersOnceAndSkipsDuplicatesOnRerun() throws InterruptedException {
        TaskRun first = waitUntilFinished(taskRunner.start(ORDER_IMPORT_TASK, RunTrigger.MANUAL));

        assertThat(first.getStatus()).isEqualTo(RunStatus.SUCCESS);
        assertThat(first.getRecordsImported()).isPositive().isEqualTo(first.getRecordsProcessed());
        assertThat(first.getScreenshotFile()).isNotNull();
        assertThat(orderRepository.count()).isEqualTo(first.getRecordsImported().longValue());

        TaskRun second = waitUntilFinished(taskRunner.start(ORDER_IMPORT_TASK, RunTrigger.MANUAL));

        assertThat(second.getStatus()).isEqualTo(RunStatus.SUCCESS);
        assertThat(second.getRecordsImported()).isZero();
        assertThat(orderRepository.count()).isEqualTo(first.getRecordsImported().longValue());
    }

    @Test
    void retriesThenFailsWhenPasswordIsWrong() throws InterruptedException {
        TaskRun run = waitUntilFinished(taskRunner.start(WRONG_PASSWORD_TASK, RunTrigger.MANUAL));

        assertThat(run.getStatus()).isEqualTo(RunStatus.FAILED);
        assertThat(run.getAttempts()).isEqualTo(2);
        assertThat(run.getMessage()).contains("登入失敗");
        assertThat(run.getLog()).contains("秒後重試");
        assertThat(run.getScreenshotFile()).isNotNull();
    }

    private TaskRun waitUntilFinished(TaskRun started) throws InterruptedException {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(90));
        while (Instant.now().isBefore(deadline)) {
            TaskRun run = runRepository.findById(started.getId()).orElseThrow();
            if (run.getStatus() != RunStatus.RUNNING) {
                return run;
            }
            Thread.sleep(500);
        }
        throw new AssertionError("執行逾時：run " + started.getId());
    }
}
