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

## 系統架構

前端打包後放進 Spring Boot 的靜態資源，部署時只有**一個 jar 加一個資料庫**，不需要另外架設網頁伺服器、訊息佇列或排程服務。

```mermaid
flowchart TB
    UI["管理畫面<br/>Vue 3 + Quasar"]

    subgraph APP["Spring Boot 應用程式"]
        API["REST API<br/>web"]
        SCHED["動態排程<br/>TaskScheduleService"]
        RUNNER["執行引擎<br/>TaskRunner"]
        ROBOT["機器人<br/>Robot 實作"]
        SESSION["瀏覽器工作階段<br/>RobotSession"]
        IMPORT["訂單匯入<br/>OrderImportService"]
        SUPPLIER["模擬供應商網站<br/>/supplier"]
    end

    CHROME["Chromium<br/>由 Playwright 控制"]
    DB[("PostgreSQL / H2")]
    FILES[("截圖檔案")]

    UI -->|"HTTP 輪詢"| API
    API -->|"立即執行"| RUNNER
    API -->|"修改 cron、啟用或停用"| SCHED
    SCHED -->|"時間到觸發"| RUNNER
    RUNNER -->|"背景執行、失敗重試"| ROBOT
    ROBOT --> SESSION
    SESSION --> CHROME
    CHROME -->|"登入、點擊、下載"| SUPPLIER
    ROBOT --> IMPORT
    IMPORT --> DB
    RUNNER -->|"狀態與逐步紀錄"| DB
    SESSION --> FILES
```

### 一次執行的流程

```mermaid
sequenceDiagram
    participant T as 排程或使用者
    participant R as TaskRunner
    participant D as 資料庫
    participant B as Robot 與瀏覽器

    T->>R: start(taskId)
    R->>R: 檢查同一任務是否正在執行
    R->>D: 建立執行紀錄（RUNNING）
    R-->>T: 立即回傳，不等待完成
    loop 最多「重試次數 + 1」次，成功就停止
        R->>B: 開新的瀏覽器並執行機器人
        B->>D: 每個步驟即時寫入紀錄
        B-->>R: 成功結果或例外
        R->>B: 截圖，關閉瀏覽器
    end
    R->>D: 更新為 SUCCESS 或 FAILED
```

### 目錄結構

```
rpa-scheduler/
├─ backend/src/main/java/com/aweit/rpa/
│  ├─ web/          REST API 與回傳格式（Views）
│  ├─ service/      排程、執行引擎、CSV 解析與匯入
│  ├─ robot/        Robot 介面、各機器人實作、瀏覽器工作階段
│  ├─ domain/       JPA Entity 與列舉
│  ├─ repository/   Spring Data JPA 查詢
│  ├─ config/       執行緒池、設定值、示範資料
│  └─ supplier/     模擬供應商網站（示範用，與平台本身無關）
├─ frontend/src/
│  ├─ pages/        總覽、排程任務、執行紀錄、匯入的訂單
│  ├─ components/   執行明細視窗、執行列表、狀態標籤
│  └─ api.ts        型別化的 API 呼叫
├─ Dockerfile       前端 → 後端 → 執行環境，三階段建置
└─ docker-compose.yml
```

### 資料模型

| 資料表 | 內容 | 關聯 |
| --- | --- | --- |
| `rpa_task` | 任務設定：機器人類型、目標網站、cron、重試次數、人工作業分鐘數 | 一個任務有多次執行 |
| `task_run` | 每次執行：觸發方式、狀態、嘗試次數、耗時、筆數、逐步紀錄、截圖檔名 | `task_id` → `rpa_task` |
| `supplier_order` | 匯入的訂單，`order_no` 有唯一限制 | `run_id` 記錄由哪次執行匯入 |

### API

| 方法 | 路徑 | 用途 |
| --- | --- | --- |
| GET | `/api/dashboard` | 總覽統計 |
| GET | `/api/tasks` | 任務列表，含下次執行時間與最近一次結果 |
| PUT | `/api/tasks/{id}` | 修改 cron、啟用狀態、重試次數 |
| POST | `/api/tasks/{id}/run` | 立即執行；回傳 202，正在執行中則回傳 409 |
| GET | `/api/runs`、`/api/runs/{id}` | 執行紀錄、逐步明細 |
| GET | `/api/runs/{id}/screenshot` | 執行截圖 |
| GET | `/api/orders` | 匯入的訂單 |

## 技術

| 層 | 技術 |
| --- | --- |
| 後端 | Java 17、Spring Boot 3.5、Spring Data JPA |
| 瀏覽器自動化 | Playwright for Java 1.49（Chromium） |
| 排程 | Spring `ThreadPoolTaskScheduler`＋`CronTrigger`，時區 Asia/Taipei |
| 前端 | Vue 3、TypeScript、Quasar、Vite |
| 資料庫 | PostgreSQL 16（Docker）／H2（本機開發） |
| 部署 | Docker 多階段建置、Docker Compose |
| CI | GitHub Actions：前端建置、單元測試、**真的開瀏覽器的端對端測試**、Docker 映像檔建置 |

### 關鍵技術

**1. 動態排程**（[`TaskScheduleService`](backend/src/main/java/com/aweit/rpa/service/TaskScheduleService.java)）

Spring 的 `@Scheduled` 通常把 cron 寫在程式或設定檔，修改後要重啟。這裡改由資料庫保存 cron，啟動時逐一註冊；在畫面上修改時，取消舊的 `ScheduledFuture` 再重新註冊，立即生效。

**2. 排程與執行分開**（[`ExecutorConfig`](backend/src/main/java/com/aweit/rpa/config/ExecutorConfig.java)）

觸發排程與執行機器人使用不同的執行緒池，機器人跑很久也不會拖延其他任務的觸發。瀏覽器很吃資源，所以同時最多執行 2 個，其餘排隊。

**3. 可擴充的機器人**（[`Robot`](backend/src/main/java/com/aweit/rpa/robot/Robot.java)）

採用策略模式：Spring 自動收集所有 `Robot` 實作，執行引擎依 `RobotType` 選用。機器人只負責操作步驟，失敗就丟出例外；重試、紀錄、截圖都由平台處理。

**4. 瀏覽器隔離**（[`RobotSession`](backend/src/main/java/com/aweit/rpa/robot/RobotSession.java)）

Playwright 物件不是執行緒安全的，所以每次嘗試都開新的瀏覽器，並實作 `AutoCloseable`，用完自動關閉。重試時也不會受到上一次殘留的登入狀態影響。

**5. 失敗重試與可追查性**（[`TaskRunner`](backend/src/main/java/com/aweit/rpa/service/TaskRunner.java)）

失敗後等 3 秒重試，次數可依任務設定（0～5 次）。每一步即時寫入資料庫，前端每隔幾秒輪詢，就能看到目前進度；每次嘗試結束都會截圖，失敗時看得到當下的畫面。

**6. 避免重複**

- 執行不重疊：同一個任務還沒跑完時，排程會略過，手動觸發會收到提示。
- 資料不重複：匯入前先檢查訂單編號，資料庫再以唯一限制把關；整批匯入在同一個交易內，中途失敗會全部還原，可以安全重跑。
- 不留殭屍紀錄：應用程式啟動時，把上次中斷的執行標記為失敗。

**7. 真實的端對端測試**（[`RobotEndToEndTest`](backend/src/test/java/com/aweit/rpa/RobotEndToEndTest.java)）

內建模擬供應商網站，測試不依賴外部網站。CI 會真的開啟瀏覽器，驗證匯入成功、重跑不重複、密碼錯誤時重試後失敗。

### 為什麼選 Playwright，而不是 Selenium

兩者都能用 Java 操作瀏覽器，主要差異如下：

| 比較 | Playwright 1.49 | Selenium 4 |
| --- | --- | --- |
| 控制方式 | 透過內附的驅動程式，以持續連線控制瀏覽器（Chromium 走 CDP） | 以 W3C WebDriver 標準為主，經由 ChromeDriver 等驅動程式逐一送出指令；新版逐步加入雙向的 WebDriver BiDi |
| 等待元素 | 點擊、輸入前自動等待元素可見、可操作 | 通常要自己寫 `WebDriverWait` 等等待條件 |
| 檔案下載 | 內建 `waitForDownload()`，直接取得下載完成的檔案 | 通常要設定下載資料夾，再自行判斷檔案是否下載完成 |
| 工作階段隔離 | `BrowserContext`：同一個瀏覽器內可開多個互相獨立的登入狀態 | 通常每個工作階段開一個瀏覽器 |
| 瀏覽器版本 | 每版 Playwright 搭配固定版本的瀏覽器，環境一致 | 使用電腦上安裝的瀏覽器，Selenium Manager 可自動配對驅動程式 |
| 支援的瀏覽器 | Chromium、Firefox、WebKit，也可用已安裝的 Chrome、Edge | Chrome、Edge、Firefox、Safari，以及 Edge 的 IE 模式 |
| 生態系 | 較新，資源較少 | 歷史久，資源多，Selenium Grid 可分散到多台主機 |

本專案的工作是「登入 → 點擊 → 下載 CSV」，選 Playwright 的原因：

- **自動等待**：網站變慢時，不必到處加等待程式，較不容易時好時壞。
- **下載處理簡單**：[`SupplierOrderImportRobot`](backend/src/main/java/com/aweit/rpa/robot/SupplierOrderImportRobot.java) 用一行 `waitForDownload()` 就取得檔案。
- **部署單純**：官方 Docker 映像檔已包含瀏覽器與系統套件，版本固定。

如果目標網站**只支援 IE**（例如較舊的企業或政府系統）、必須用真正的 Safari，或公司已有 Selenium Grid，則 Selenium 較合適。

### 如何新增自動化情境

例如「下載銀行對帳單」「上傳政府申報檔」：

1. 在 `RobotType` 加一個類型
2. 寫一個類別實作 `Robot`，加上 `@Component`
3. 在資料庫新增一筆 `rpa_task`（目前畫面只能修改既有任務，示範任務由 `DataInitializer` 建立）

排程、重試、紀錄與截圖都能直接沿用。

### 示範範圍與正式環境的差異

這是示範專案，正式上線前需要補上：

| 項目 | 目前做法 | 正式環境建議 |
| --- | --- | --- |
| 登入與權限 | 管理畫面與 API 沒有登入機制 | 加上 Spring Security 或串接公司 SSO |
| 網站密碼 | 明文存在資料庫（API 不會回傳） | 加密，或使用密碼管理工具 |
| 多台主機 | 執行中的任務記在記憶體，只支援單一執行個體 | 改用資料庫鎖，例如 ShedLock |
| 資料表變更 | Hibernate `ddl-auto: update` | 改用 Flyway 或 Liquibase |
| 失敗通知 | 只能在畫面上查看 | 串接 Email 或通訊軟體 |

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
