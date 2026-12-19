package com.aweit.rpa.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.aweit.rpa.domain.RobotType;
import com.aweit.rpa.domain.RpaTask;
import com.aweit.rpa.domain.RunStatus;
import com.aweit.rpa.repository.RpaTaskRepository;
import com.aweit.rpa.repository.TaskRunRepository;

/** 第一次啟動時建立示範任務；重新啟動時把上次中斷的執行標記為失敗 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final RpaTaskRepository taskRepository;
    private final TaskRunRepository runRepository;
    private final RpaProperties properties;

    public DataInitializer(RpaTaskRepository taskRepository, TaskRunRepository runRepository,
            RpaProperties properties) {
        this.taskRepository = taskRepository;
        this.runRepository = runRepository;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        runRepository.findAll().stream()
                .filter(r -> r.getStatus() == RunStatus.RUNNING)
                .forEach(r -> {
                    r.appendLog("應用程式重新啟動，這次執行被中斷");
                    r.finish(RunStatus.FAILED, "應用程式重新啟動，執行中斷");
                });

        if (taskRepository.count() > 0) {
            return;
        }
        String url = properties.supplierBaseUrl();
        taskRepository.save(task("每日供應商訂單匯入",
                "每個工作日早上 8 點登入供應商網站，下載當天的訂單 CSV 並匯入系統。原本由採購人員每天手動下載、整理、登打。",
                RobotType.SUPPLIER_ORDER_IMPORT, url, "demo1234", "0 0 8 * * MON-FRI", true, 2, 20));
        taskRepository.save(task("供應商網站健康檢查",
                "每小時確認供應商網站能正常開啟與登入，網站異常時先留下紀錄與截圖。",
                RobotType.WEBSITE_HEALTH_CHECK, url, "demo1234", "0 0 * * * *", true, 0, 5));
        taskRepository.save(task("訂單匯入（密碼錯誤示範）",
                "故意設定錯誤的密碼，示範失敗時的自動重試、錯誤紀錄與截圖。",
                RobotType.SUPPLIER_ORDER_IMPORT, url, "wrong-password", "0 30 8 * * MON-FRI", false, 1, 20));
    }

    private static RpaTask task(String name, String description, RobotType type, String url, String password,
            String cron, boolean enabled, int maxRetries, int manualMinutes) {
        RpaTask t = new RpaTask();
        t.setName(name);
        t.setDescription(description);
        t.setRobotType(type);
        t.setTargetUrl(url);
        t.setUsername("demo");
        t.setPassword(password);
        t.setCron(cron);
        t.setEnabled(enabled);
        t.setMaxRetries(maxRetries);
        t.setManualMinutesPerRun(manualMinutes);
        return t;
    }
}
