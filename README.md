# 樂齡出遊

國立嘉義大學 資管系 手機應用程式設計 學科競賽｜USR 第 8 組

給社區關懷據點「長者半日遊」用的 Android App。長者能自己判斷走不走得完、確定有沒有報上，需要幫忙時不必在大家面前解釋；帶隊志工能建立查核過的行程、確認名額、回覆長者。

## 主要功能

**長者端**：逐段步行時間與查核狀態、三步驟報名（1 或 2 人）、免理由取消、出遊當天一鍵回報（只給帶隊者看）、一鍵撥給帶隊者、出發前 1 天與 1 小時提醒、字級三段、唸給我聽。

**志工端**：建立／編輯行程（逐段實地查核）、確認名額或標示額滿、依緊急程度回覆長者回報。

## 技術與架構

- Kotlin、Jetpack Compose（Material 3），minSdk 24
- 資料：SQLite 資料庫（`outing.db`，5 張表：行程、路段、報名、回報、個人設定），只存在這支手機
- 通知與提醒：`NotificationCompat`、`AlarmManager`，開機後由 `BootReceiver` 重排
- 語音：Android `TextToSpeech`

| 檔案 | 內容 |
|---|---|
| `Model.kt` | 資料類別、規則檢查（有單元測試）、`Store` 存讀檔 |
| `MainActivity.kt` | 進入點、身分切換、頁面導覽 |
| `Elder.kt` | 長者端畫面 |
| `Volunteer.kt` | 志工端畫面 |
| `Intro.kt` | 開場動畫、選身分、使用教學 |
| `Components.kt` | 共用元件、場景插圖 |
| `Notify.kt` | 通知、出發提醒、開機重排 |

## 建置與測試

用 Android Studio 開啟專案後直接執行，或：

```
./gradlew assembleRelease        # 產生 app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest      # 單元測試
./gradlew connectedDebugAndroidTest  # 存檔測試（需要模擬器；會清掉 App 資料）
```

## 限制

- 長者與志工在同一支手機切換身分，尚未跨裝置同步。
- 需求來自 AI 模擬訪談，仍待真人驗證；示範行程與電話為虛構。

AI 協作過程見 [docs/AI協作紀錄.md](docs/AI協作紀錄.md)。
