package com.aweit.rpa.robot;

import org.springframework.stereotype.Component;

import com.aweit.rpa.domain.RobotType;
import com.aweit.rpa.domain.RpaTask;
import com.microsoft.playwright.Page;

/** 定期確認網站能開、能登入，出問題時在使用者發現之前就留下紀錄與截圖 */
@Component
public class WebsiteHealthCheckRobot implements Robot {

    @Override
    public RobotType type() {
        return RobotType.WEBSITE_HEALTH_CHECK;
    }

    @Override
    public RobotResult run(RpaTask task, RobotSession session, Long runId) {
        Page page = session.page();

        long start = System.currentTimeMillis();
        session.log("開啟登入頁：" + task.getTargetUrl() + "/login");
        page.navigate(task.getTargetUrl() + "/login");
        page.waitForSelector("#login");
        long loginPageMs = System.currentTimeMillis() - start;
        session.log("登入頁載入完成（%d ms）".formatted(loginPageMs));

        start = System.currentTimeMillis();
        page.fill("#username", task.getUsername());
        page.fill("#password", task.getPassword());
        page.click("#login");
        page.waitForLoadState();
        if (page.locator("#login-error").isVisible()) {
            throw new IllegalStateException("登入失敗：帳號或密碼錯誤");
        }
        page.waitForSelector("#orders");
        long ordersPageMs = System.currentTimeMillis() - start;
        session.log("登入並進入訂單頁（%d ms）".formatted(ordersPageMs));

        return new RobotResult(0, 0, "網站正常：登入頁 %d ms、訂單頁 %d ms".formatted(loginPageMs, ordersPageMs));
    }
}
