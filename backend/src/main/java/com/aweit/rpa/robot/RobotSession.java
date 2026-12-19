package com.aweit.rpa.robot;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.function.Consumer;

import com.aweit.rpa.config.RpaProperties;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * 一次機器人執行所用的瀏覽器。Playwright 的物件不是執行緒安全的，
 * 所以每次執行都開一個新的，用完就關。
 */
public class RobotSession implements AutoCloseable {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Playwright playwright;
    private final Browser browser;
    private final BrowserContext context;
    private final Page page;
    private final Consumer<String> logSink;
    private final ZoneId zone;

    public RobotSession(RpaProperties properties, Consumer<String> logSink) {
        this.logSink = logSink;
        this.zone = properties.zone();
        RpaProperties.Browser cfg = properties.browser();

        Playwright.CreateOptions createOptions = new Playwright.CreateOptions();
        if (cfg.useInstalledBrowser()) {
            // 使用電腦上已安裝的瀏覽器時，不必下載 Playwright 內建的 Chromium
            createOptions.setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1"));
        }
        this.playwright = Playwright.create(createOptions);

        BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions().setHeadless(cfg.headless());
        if (cfg.useInstalledBrowser()) {
            launchOptions.setChannel(cfg.channel());
        }
        this.browser = playwright.chromium().launch(launchOptions);
        this.context = browser.newContext(new Browser.NewContextOptions()
                .setAcceptDownloads(true)
                .setViewportSize(1280, 800)
                .setLocale("zh-TW"));
        this.context.setDefaultTimeout(15_000);
        this.page = context.newPage();
    }

    public Page page() {
        return page;
    }

    public void log(String message) {
        logSink.accept(LocalTime.now(zone).format(TIME) + "  " + message);
    }

    public void screenshot(Path file) {
        try {
            Files.createDirectories(file.getParent());
            page.screenshot(new Page.ScreenshotOptions().setPath(file).setFullPage(true));
        } catch (Exception e) {
            log("截圖失敗：" + e.getMessage());
        }
    }

    @Override
    public void close() {
        context.close();
        browser.close();
        playwright.close();
    }
}
