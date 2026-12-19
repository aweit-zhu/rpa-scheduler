# RPA 排程管理平台

讓機器人處理每天重複的電腦作業。這個專案示範一個常見的情境：**每天早上登入供應商網站、下載訂單、再登打進公司系統**。機器人會依排程自動完成這些步驟，失敗時自動重試，每一步都留下紀錄與截圖。

[![CI](https://github.com/aweit-zhu/rpa-scheduler/actions/workflows/ci.yml/badge.svg)](https://github.com/aweit-zhu/rpa-scheduler/actions/workflows/ci.yml)

![總覽](docs/dashboard.png)

## 機器人做了什麼

```
排程時間到（例如週一至週五 08:00）
   │
   ▼
① 開啟供應商網站 → ② 輸入帳號密碼登入 → ③ 進入今日訂單 → ④ 點擊「下載 CSV」
   │
   ▼
⑤ 解析 CSV，匯入資料庫（已存在的訂單編號自動略過，重複執行也不會重複匯入）
   │
   ├─ 成功：記錄筆數、耗時、最後畫面截圖
   └─ 失敗：記錄錯誤與失敗當下的截圖，依設定自動重試
```

專案內建一個**模擬的供應商網站**（`/supplier`），有登入頁、訂單列表與 CSV 下載，讓機器人有真的可以操作的對象，不需要連到任何外部服務。

## 功能

| 頁面 | 說明 |
| --- | --- |
| 總覽 | 已省下的人工時間、自動匯入的訂單數、執行成功率、最近的執行 |
| 排程任務 | 啟用／停用、立即執行、修改 cron 與重試次數，**修改後立即生效，不必重啟** |
| 執行紀錄 | 每次執行的逐步紀錄與截圖；執行中可以即時看到機器人進行到哪一步 |
| 匯入的訂單 | 機器人匯入的資料，可以追溯是哪一次執行匯入的 |

![排程任務](docs/tasks.png)

內建 3 個示範任務：

- **每日供應商訂單匯入**：週一至週五 08:00，失敗重試 2 次
- **供應商網站健康檢查**：每小時確認網站能開啟與登入
- **訂單匯入（密碼錯誤示範）**：故意設定錯誤的密碼，展示失敗、重試與錯誤截圖

## 技術

| 層 | 技術 |
| --- | --- |
| 後端 | Java 17、Spring Boot 3.5、Spring Data JPA |
| 瀏覽器自動化 | Playwright for Java（Chromium） |
| 排程 | Spring `ThreadPoolTaskScheduler`＋`CronTrigger`，依資料庫設定動態排程，時區 Asia/Taipei |
| 前端 | Vue 3、TypeScript、Quasar |
| 資料庫 | PostgreSQL（Docker）／H2（本機開發） |
| 部署 | Docker 多階段建置、Docker Compose |
| CI | GitHub Actions：前端建置、單元測試、**真的開瀏覽器的端對端測試**、Docker 映像檔建置 |

### 設計重點

- **新增自動化情境只要寫一個類別**：實作 `Robot` 介面（例如「下載銀行對帳單」「上傳政府申報檔」），排程、重試、紀錄、截圖都由平台處理。
- **每次執行獨立的瀏覽器**：Playwright 物件不是執行緒安全的，每次執行開一個新的瀏覽器，用完就關；同時最多執行 2 個，避免吃光主機資源。
- **同一個任務不會重複執行**：上一次還沒跑完時，排程或手動觸發都會被擋下。
- **重新啟動不留下殭屍紀錄**：應用程式啟動時，把上次中斷的執行標記為失敗。

## 執行方式

### Docker（推薦）

```bash
docker compose up --build
```

開啟 http://localhost:8080 ，到「排程任務」按「立即執行」，就能看到機器人工作。模擬供應商網站在 http://localhost:8080/supplier （帳號 demo／demo1234）。

### 本機開發

需要 JDK 17、Maven、Node.js 20。

```bash
# 前端（打包到 backend/src/main/resources/static）
cd frontend && npm install && npm run build

# 後端：使用電腦上已安裝的 Google Chrome
cd backend
RPA_BROWSER_CHANNEL=chrome mvn spring-boot:run
```

開發前端時可以另外執行 `npm run dev`（http://localhost:5173 ，API 會轉給 8080）。

### 測試

```bash
cd backend
mvn test                                       # 單元測試
RPA_E2E=true RPA_BROWSER_CHANNEL=chrome mvn test  # 加上端對端測試：真的開瀏覽器跑完整流程
```

## 作者

朱偉誌（阿偉）｜資深 Java 全端工程師，專長是系統整合與流程自動化。

- GitHub：[@aweit-zhu](https://github.com/aweit-zhu)
- Email：aa4192696@gmail.com
