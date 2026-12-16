# BO NHO DU AN & QUY TAC VANG — VO LAM IDLE ANDROID
- Thu muc goc: `D:\Clier Võ Lâm Idle\2 Data code app android\volam-idle-TEST`
- Phien ban hien tai: `5.5.13` (`versionCode = 50513`) | `SCRIPT_VER = "vlmauto-105"` (tiep sau `697a857` tren `upstream/main`)
- Webgame tham chieu DOM / engine (~70% tuong dong): `D:\src vlidle\volam-free-idle-main`

## 1. GIT REMOTES & LICH SU GAN NHAT
- `upstream`: `https://github.com/binhdvk29-hub/clien-volamidle.git` (nhanh chinh `main`, Release tag `v5.5.x`)
- `test`: `https://github.com/binhdvk29-hub/tool-test.git` (dang o commit cu `01107e4`, khong push de neu chua duoc yeu cau)
- Release 5.5.13 (`vlmauto-105`): tach 3 dong may (`MOBILE_TABLET`, `CLOUD_PHONE`, `EMULATOR`) trong `DeviceProfiler`/`DeviceProfileDialog`/`SidebarView`/`GameTabManager`, giu chung 1 loi Auto `1.0x`; fix ket Pho Ban bang `analyzeDungeonPanelDom` (`button[data-dg]`, bo qua `#wbGo`/`Khieu chien` Boss Tuan), `detectDungeonExhaustedInLiveUi()` (`het luot pho ban`), va `getDeviceProfileTiming()` (`pbModalPollMs` 2.8s cho CloudPhone).
- `697a857` Release 5.5.12 (`vlmauto-104`): fix tra che do sau khi xong hoat dong (`afterDailyEnabled` -> Leo Thap / Luyen Cong): giu `pld_skip` 30p (cho 18s), khong xoa `st_soft_skip`/`pb_soft_skip`/`pld_skip` con han trong `onSweep7Min`, them `stNoHelperSince` & backoff cho `st_soft_skip`/`pb_soft_skip`, chan ping-pong `pbxDomVerifiedToday`, siet `isInTowerNow()` & `tower_reenter` bounce khi `#mswBtn` lech `I.tower === false`, dong bo `BƯỚC 4` + restore tu `mode === 'tbk'`.
- `12fa606` Release 5.5.11 (`vlmauto-103`): tach nhip ve Canvas khoi dong ho logic `1.0x` (`safeDelta <= 155ms`), bo rAF `500ms` & `runLowSpecSync` cua Sieu nhe, giam ve tab phu luoi nhieu tab (`__vlmMultiTabUnselected`), `FULL_EVERY = 24L` & `getCachedInfo` trong `tick()`.
- `073adbb` CI fix: tu dong doc `versionName` cho GitHub Release tag (`v${{ steps.ver.outputs.version }}`).
- `a6d93b1` Release 5.5.10 (`vlmauto-102`): Boss HK uu tien so 1 ke ca khi bat `Chi Leo Thap` & tu quay lai ngay khi Boss HK chet; gian `IDLE_COLLAPSE_MS = 45000` + tam dung khi nguoi choi cham/dieu khien (`__isUserTouching`, `_jsPointerActive`); fix khoi phuc Bang chat khi tat `Sieu nhe`.
- `447c4ed` Release 5.5.9 (`vlmauto-101`): fix nhan dien `#ctrlBtn` Auto on/off & selector UI2.0/`#actBtn`/regex `Vao (con X/Y luot)`
- `8ac975a` Release 5.5.8 (`vlmauto-100`): fix `Chi Leo Thap`/Boss HK override, soft-skip Sat Thu/Pho Ban, bao ve `I._fallback`, CloudPhone FPS threshold 5 tab
- `087fafb` Release 5.5.7 (`vlmauto-99`): fix KeepAliveService API 29-33, `isTrustedGithubUrl`, `reloadTab`, `loginAllJob`, split-screen `onStop()`, responsive Phone/Tablet/Emulator/CloudPhone
- `637ff3d` Release 5.5.6 (`vlmauto-98`): fix `__sm is not defined`, tu go co `pbx`, chong sot Pho Ban 8 tab

## 2. QUY TAC BUILD & KIEM THU BAT BUOC
- 3 file trong tam: `AutoConfigDialog.kt` (UI), `GameAutoPilot.kt` (`BOOTSTRAP_JS` + tick), `GameScriptInjector.kt` (cau noi JS & dang nhap).
- Truoc khi commit `GameAutoPilot.kt`: kiem tra so ngoac `{ == }` va tong so `"""` la so chan; **KHONG `git add .agent/` hay `.gemini/`**.
- Build Release CI: GitHub Actions (`.github/workflows/main.yml`) dung `ubuntu-latest`, JDK 21, Gradle 9.3.1, ky keystore tu Secrets, va tu dong trich xuat `versionName` tu `app/build.gradle.kts` (`v${{ steps.ver.outputs.version }}`) de `AppUpdateManager` nhan dung `releases/latest` moi nhat (khong hardcode `tag_name`).
- Kiem tra local tren Windows (duong dan co dau `Võ Lâm` khien `Gradle Test Executor` loi encoding `@argfile`/APK path):
  1. Chay `gradle :app:compileReleaseKotlin :app:compileDebugUnitTestKotlin :app:bundleDebugClassesToRuntimeJar --offline --no-daemon` (bat buoc co `bundleDebugClassesToRuntimeJar` de cap nhat `classes.jar`!).
  2. Chay du 5 suite (`ExampleUnitTest`, `TabLayoutPlanTest`, `AutoPilotAndOptTest`, `UpdateRulesTest`, `ExampleRobolectricTest`) bang `java` qua classpath tuong doi tu thu muc `app/` va xac nhan tat ca pass truoc khi push.

## 3. NHUNG DIEU DA LAM DUOC — BAT BUOC BAO LUU KHI VA SAU
1. **Thu tu & Tach rieng Hoat dong (`cheDo` + `troThu`):**
   - Thu tu chuan: `Da Tau` (`dt`) -> `Sat Thu / Phong Lang Do` (`st`/`pld`) -> `Pho Ban` (`pb`) -> `Thong Thien Thap / TBK` (`tbk`) -> `Sau khi xong HD` (`farm` hoac `tower`). Khi bat `Chi Leo Thap` (`thapNeDon`) thi uu tien tuyet doi `'tower'`.
   - `troThu()` dong bo bat/tat rieng `dt` va `st`, khoa `wantSt = false` khi `dtPendingNow` con luot, bo qua khi `I._fallback`, dung retry `12s` khi `needTurnOn`.
2. **Bao ve Leo Thap, Boss HK #1 & Thao tac thu cong (`GameAutoPilot.kt`):**
   - **Boss Hoang Kim la uu tien so 1** (ke ca khi bat `Chi Leo Thap` / `thapNeDon`): den 4 moc (`12:00`, `15:30`, `19:30`, `22:00`, cua so `-1p -> +20p`) van chuyen sang `'farm'` san Boss HK; chi cho danh not Pho Ban (`I.dg`) / Sat Thu (`I.sat`) dang do hoac hoi phuc (`I.dead`). `detectBossHkState()` theo doi `#u20boss`, log/chat & kill count de tu dong quay lai `'tower'` / `savedBossPrev` ngay sau khi Boss HK chet (va luu `bossHkClearedSlot` de khong nhay ra lai trong cung khung gio). Chi ghi `A.bossHkUserBypassSlot` neu user tu thao tac **sau** `A.bossHkSwitchedAt`.
   - Nhanh khoi phuc `!want && prev` chi khoi phuc khi `mode === 'quest' || mode === 'dg'`, khong bao gio keo `mode === 'tower'` ve `'farm'`.
   - Luu y engine game (`rewards-01.js` `Cs(true)`): khi guc trong Thap, game tu doi `o.mode = "farm"`, nen `GameAutoPilot` can giu `want === 'tower'` de tu vao lai sau hoi phuc.
   - **Tu thu gon UI & Full man hinh an toan (`autoCollapseUiIfIdle`):** `IDLE_COLLAPSE_MS = 45000` (45s), tam dung hoan toan khi nguoi choi dang giu/keo/dieu khien (`window.__isUserTouching`, `A._jsPointerActive`, `pointermove`/`touchmove`/`scroll`/`Key`/`KeepAliveWebView.dispatchTouchEvent`).
3. **Sieu nhe, Tiet kiem Render & Dong ho 1.0x (`GameScriptInjector.kt`, `GameTabManager.kt`, `GameWebViewContainer.kt`):**
   - Tach roi **ve Canvas** (`shouldSkipAllRender` voi `__vlmUltraLightSkipRender` / `__vlmMultiTabUnselected` / `__isAppInBackground`) khoi **dong ho mo phong game `virtualTime`**: `safeDelta` giu tran `<= 155ms` (`< 166.7ms` = 10 substep `1/60s` trong `game-loop-01.js`) va `bgInterval` = `135/125/115/95ms`, bao dam game luon chay dung **`1.0x` toc do that** ke ca khi bat Sieu nhe, tab nen, hoac luoi nhieu tab.
   - `setTabUltraLight(tabIndex, enabled)` goi `wakeWebViewForAutomation()`, KHONG boc `rAF` 2 FPS va KHONG mo trom modal He thong (`runLowSpecSync`); khi tat (`false`) goi `restoreChatUi()`, xoa `__vlm-ul-on`/`__vlm-ul-awake`, go `#__vlm_ultra_light_css`, khoi phuc `u20logoff`/`.quiet`, va ban `resize` + `requestAnimationFrame`.
   - `GameAutoPilot` dung `FULL_EVERY = 24L`, `220ms` stagger, va `getCachedInfo(1800)` trong `tick()` (tu huy cache khi `api(act !== 'info')`) de khong tac hang doi `#vlmAuto` tren nhieu tab.
3. **Chong bo sot Pho Ban & Sat Thu tren CloudPhone / 4–8 tab:**
   - Khong khoa cung ca ngay (`stx = 1` / `pbx = 1`) khi API chua xac nhan het luot:
     - **Sat Thu**: Chi dem `stIdleSince` khi `!I._fallback && I.autoSt === true && !onBoatNow` sau `75s`, dung khoa tam `st_soft_skip` (`8p`); chi `stHetApi` moi ghi `dayAdd('stx', 1)`. `syncDailyDoneFlags` tu go `stx` neu API bao `I.sat` hoac `stCon > 0` / `satCon > 0`.
     - **Pho Ban**: `pb_probe` bat dau sau `32s`, soft-skip `3p` o moc `75s/95s`; `probeDungeonInQuestTab()` poll toi da `1200ms + 200ms` cho tab nen CloudPhone (4 FPS), kiem tra `hasCardMarker`, va chi ket luan het luot khi `hetCount + zeroCount >= 2` & khong con nut Vao kha dung (`/\bvao\b[^0-9]{0,12}[1-9]\d*\s*\/\s*\d+/`). `isDungeonListExhaustedInDom()` cung phai kiem tra tuong tu.
   - Chan `I._fallback` trong `cheDo()` (`!forceOnlyTower`), `troThu()` va Buoc 4 `selectTrainingMap()` de mot nhip `info()` cham khong lam nhay bo Da Tau/Sat Thu/Pho Ban.
4. **Khop DOM thuc te cua Webgame (`volam-free-idle-main`):**
   - Nut Auto ingame la `#ctrlBtn` (`classList.contains('on')` = bat; khong co `.on` / `title` `"Tu dieu khien (F)"` = tat -> phai tra ve `'off'`, tranh tra `'unknown'` khien `ensureGameAutoOn` khong click bat lai sau khi click canvas goi `Wa("manual", true)`).
   - Mo Pho Ban ho tro du: `#actBtn` -> `#actTabs [data-a="dg"]`, Legacy `#tabs [data-t="quest"]` -> `[data-qt="act"]` -> `[data-act="dg"]`, va UI 2.0 `#u20menu [data-u="quest"]` (dong `#u20wx` o `finally`).
5. **Da thiet bi & Vong doi Android:**
   - `KeepAliveService`: 3-arg `startForeground(..., SPECIAL_USE)` chi goi tren API 34+ (`UPSIDE_DOWN_CAKE`), API 29–33 dung fallback 2 tham so.
   - `MainActivity`: goi `onAppBackgrounded()` tai `onStop()` (khong dung `onPause()` de tranh dong bang split-screen/multi-window), `onAppForegrounded()` tai `onStart()`, cutout `SHORT_EDGES` cho PC fullscreen.
   - `DeviceProfiler`: `autoFpsThresholdTabCount()` = `5` cho `CLOUD_PHONE` (1–4 tab giu 60 FPS), `2` cho `EMULATOR`; `scheduleNextOrbitTick` giu `900ms` o tab nen neu `isTowerOrbitEnabled()` dang bat.
   - `AppUpdateManager.isTrustedGithubUrl`: chi chap nhan HTTPS host GitHub chinh thuc; `GameTabManager.reloadTab()` go co OOM/recovery truoc khi mo/reload tab.

## 4. BAI HOC TU CAC LOI DA MAC PHAI — TRANH FIX LOI NAY DE RA LOI KHAC
- **Loi khung gio uu tien chen ngang (`activeBossSlot`):** Them tinh nang theo gio nhung quen loai tru `forceOnlyTower`, `I.dg`/`I.sat`, va thao tac tay -> khien `Chi Leo Thap` va doi tay sang `Leo Thap` bi giat ra `Luyen Cong` dung 22:00. *Quy tac:* Moi rule uu tien toan cuc phai kiem tra tat ca che do doc quyen (`thapNeDon`), trang thai dang chien dau (`dg`/`sat`), va manual override.
- **Loi ep hieu nang CloudPhone qua muc:** Ep CloudPhone `>= 3` tab xuong 30 FPS + tang orbit timer nen len `2400ms` + tab an chay rAF 4 FPS (`240ms`) khien DOM modal render cham hon `550ms` -> `probeDungeonInQuestTab` doc hụt va khoa `pbx` ca ngay. *Quy tac:* Khong ha FPS/timer tren tab dang chay automation/Leo Thap ma khong tang timeout/poll DOM tuong ung.
- **Loi khoa cung ca ngay (`dayAdd('stx'/'pbx', 1)`) khong co xac nhan API:** Dung timeout ngan `45s` + co cache `A.ttLastStState` (du `I.autoSt === false`) hoac `hetCount >= 1` -> khoa mat Sat Thu/Pho Ban den 00:00. *Quy tac:* Timeout/lag chi duoc dung `soft_skip` co thoi han vai phut; chi API xac nhan het luot hoac quet du card moi khoa ngay, va phai co logic tu go khi API bao con luot.
- **Loi lech selector DOM giua gia dinh va game that:** Khong doan ID/class nhu `autoBtn` hay `/^vao\s+/` — luon doi chieu voi `volam-free-idle-main` (vi du `#ctrlBtn`, `#actBtn`, `#u20menu [data-u="quest"]`, `Vào (còn 2/2 lượt)`).
- **Loi quen `bundleDebugClassesToRuntimeJar` khi chay `JUnitCore` local:** Chay `compileDebugUnitTestKotlin` ma khong bundle runtime jar se test nham `.class` cu cua app -> luon chay du ca 3 Gradle task bien dich + jar truoc khi run test.
- **Loi bop rAF 500ms + clamp `safeDelta <= 50ms` & `runLowSpecSync` tranh modal:** Bop rAF cua Sieu nhe xuong `500ms` chong len `safeDelta <= 50ms` khien logic game chi chay `0.1x` (`10x` cham hon `Date.now()` cua AutoPilot), con `runLowSpecSync` giu `__vlmModalLockUntil` gay tac toan bo hoat dong va giat luoi nhieu tab -> luon tach rieng *tat ve Canvas* khoi *nhip simulation 1.0x* va khong mo modal he thong ngam trong Sieu nhe.
- **Loi hardcode `tag_name` trong `.github/workflows/main.yml`:** Quen sua tag release khien `AppUpdateManager` chi thay ban cu du da push code moi -> luon trich xuat `versionName` dong tu `app/build.gradle.kts`.
- **Loi ket Pho Ban do nut `#wbGo` (`Khieu chien`) & poll 1.2s:** Nut Boss Tuan nam chung tab Pho Ban lam logic fallback tuong Pho Ban con luot vinh vien -> luon doc `button[data-dg]` truoc, loai `#wbGo`/`wbClaim`/`Khieu chien`, ket hop `detectDungeonExhaustedInLiveUi()` va `pbModalPollMs = 2800ms` tren CloudPhone.
- **Tach 3 dong may nhung giu 1 loi Auto:** Dung `DeviceOptimizationMode` (`MOBILE_TABLET`, `CLOUD_PHONE`, `EMULATOR`) tach riêng tham so phan cung (`FPS`, `GC`, `stagger`, `pbModalPollMs`), khong nhan ban logic `cheDo`/`Boss HK`/`1.0x`.
