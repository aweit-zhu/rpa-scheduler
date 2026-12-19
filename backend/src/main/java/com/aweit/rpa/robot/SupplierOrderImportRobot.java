package com.aweit.rpa.robot;

import java.nio.file.Path;

import org.springframework.stereotype.Component;

import com.aweit.rpa.domain.RobotType;
import com.aweit.rpa.domain.RpaTask;
import com.aweit.rpa.service.OrderImportService;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Page;

/** 登入供應商網站 → 進入今日訂單 → 下載 CSV → 匯入資料庫 */
@Component
public class SupplierOrderImportRobot implements Robot {

    private final OrderImportService orderImportService;

    public SupplierOrderImportRobot(OrderImportService orderImportService) {
        this.orderImportService = orderImportService;
    }

    @Override
    public RobotType type() {
        return RobotType.SUPPLIER_ORDER_IMPORT;
    }

    @Override
    public RobotResult run(RpaTask task, RobotSession session, Long runId) throws Exception {
        Page page = session.page();

        session.log("開啟供應商網站：" + task.getTargetUrl());
        page.navigate(task.getTargetUrl() + "/login");

        session.log("輸入帳號密碼並登入（帳號：" + task.getUsername() + "）");
        page.fill("#username", task.getUsername());
        page.fill("#password", task.getPassword());
        page.click("#login");
        page.waitForLoadState();

        if (page.locator("#login-error").isVisible()) {
            throw new IllegalStateException("登入失敗：供應商網站回覆帳號或密碼錯誤");
        }

        page.waitForSelector("#orders");
        String count = page.textContent("#order-count");
        session.log("進入今日訂單頁，網站顯示 " + count + " 筆訂單");

        session.log("點擊「下載 CSV」");
        Download download = page.waitForDownload(() -> page.click("#download-csv"));
        Path csv = download.path();
        session.log("下載完成：" + download.suggestedFilename());

        OrderImportService.ImportResult result = orderImportService.importCsv(csv, runId);
        session.log("匯入資料庫：讀取 %d 筆，新增 %d 筆，略過重複 %d 筆"
                .formatted(result.processed(), result.imported(), result.processed() - result.imported()));

        return new RobotResult(result.processed(), result.imported(),
                "下載 %d 筆訂單，新增 %d 筆".formatted(result.processed(), result.imported()));
    }
}
