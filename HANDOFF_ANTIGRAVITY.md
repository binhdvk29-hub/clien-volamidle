# BO NHO DU AN & BAN GIAO VO LAM IDLE ANDROID -> GOOGLE ANTIGRAVITY
- Thu muc goc: `D:\Clier Võ Lâm Idle\2 Data code app android\volam-idle-TEST`
- Phien ban hien tai: `versionName = if (isTestRepo) "5.5.11-test" else "5.5.11"` (`versionCode = 50511`) | `const val SCRIPT_VER = "vlmauto-103"`
- Webgame tham chieu (~70% tuong dong): `D:\src vlidle\volam-free-idle-main`

## 1. GIT REMOTES & LICH SU COMMIT
- `upstream`: `https://github.com/binhdvk29-hub/clien-volamidle.git` (Release tag `v5.5.x`, dang dong bo)
- `test`: `https://github.com/binhdvk29-hub/tool-test.git` (commit cu `01107e4`, khong tu y ghi de)

- `12fa606` Release 5.5.11 (`vlmauto-103`): tach nhip ve Canvas khoi dong ho logic `1.0x` (`safeDelta <= 155ms`), bo rAF 2 FPS & `runLowSpecSync` trong Sieu nhe, toi uu multi-tab (`__vlmMultiTabUnselected`), `FULL_EVERY = 24L` & `getCachedInfo` trong `tick()`
- `073adbb` CI fix: trich xuat dong `versionName` cho GitHub Release tag
- `a6d93b1` Release 5.5.10 (`vlmauto-102`): Boss HK uu tien #1 ke ca `Chi Leo Thap` & quay lai sau khi Boss HK chet; gian `IDLE_COLLAPSE_MS = 45000` + tam dung khi cham/keo; fix khoi phuc Bang chat khi tat `Sieu nhe`

- `447c4ed` Release 5.5.9 (`vlmauto-101`): fix nhan dien nut `#ctrlBtn` Auto & selector UI2.0/`#actBtn`/regex `Vao (con X/Y luot)` theo src tham chieu
- `8ac975a` Release 5.5.8 (`vlmauto-100`): fix `Chi Leo Thap`/Boss HK override, soft-skip Sat Thu/Pho Ban, chan `I._fallback`, CloudPhone 5-tab FPS threshold
- `087fafb` Release 5.5.7 (`vlmauto-99`): fix KeepAliveService API 29-33, `isTrustedGithubUrl`, `reloadTab`, `loginAllJob`, split-screen `onStop()`, toi uu da thiet bi
- `637ff3d` Release 5.5.6 (`vlmauto-98`): fix `__sm is not defined` + tu go co `pbx` cu + chong sot Pho Ban 8 tab
- `3ff67f5` Release 5.5.5 (`vlmauto-97`): chong bo sot Pho Ban khi treo 8 tab Redfinger + tach rieng Da Tau va Sat Thu

## 2. KIEN TRUC & QUY TAC BUILD / TEST
- 3 file trong tam: `AutoConfigDialog.kt` (UI), `GameAutoPilot.kt` (`BOOTSTRAP_JS` + tick), `GameScriptInjector.kt` (cau noi JS & dang nhap).
- Quy tac an toan `GameAutoPilot.kt`: luon kiem tra so ngoac `{ == }` va tong so `"""` la so chan truoc khi commit; **KHONG `git add .agent/` hay `.gemini/`**.
- Build APK tu dong qua GitHub Actions (`.github/workflows/main.yml`), JDK 21, Gradle 9.3.1, ky keystore tu Secrets; step `ver` tu trich xuat `versionName` tu `app/build.gradle.kts` cho `tag_name` Release de khong lech cap nhat trong app.
- Chay test local tren Windows (`Võ Lâm` co dau trong path): chay `:app:compileReleaseKotlin :app:compileDebugUnitTestKotlin :app:bundleDebugClassesToRuntimeJar --offline --no-daemon` roi chay du 5 suite (`ExampleUnitTest`, `TabLayoutPlanTest`, `AutoPilotAndOptTest`, `UpdateRulesTest`, `ExampleRobolectricTest`) qua `JUnitCore` voi classpath tuong doi tu thu muc `app/`.

## 3. NHUNG DIEU DA HOAN THANH & BAT BUOC BAO LUU (KHONG LAM ANH HUONG O BAN VA SAU)
- **Thu tu & Tach rieng Hoat dong (`cheDo()` + `troThu()`):**
  - Da Tau (`dt`) -> Sat Thu / PLD (`st`/`pld`) -> Pho Ban (`pb`) -> Thong Thien Thap / TBK (`tbk`) -> Sau xong hoat dong (`afterDaily`: Luyen Cong hoac Leo Thap).
  - `Chi Leo Thap` (`thapNeDon`) uu tien tuyet doi `'tower'`, tat uong binh buff, khong bi Boss HK (`activeBossSlot`) keo ra `'farm'`.
- **Bao ve Leo Thap, Boss HK #1 & Thu gon UI (`GameAutoPilot.kt`, `GameTabManager.kt`):**
  - Boss HK (`12:00`, `15:30`, `19:30`, `22:00`) la uu tien so 1 ke ca khi bat `Chi Leo Thap` (`thapNeDon`), khong cat ngang `I.dg`/`I.sat` dang danh, va tu quay lai `'tower'`/`savedBossPrev` ngay khi `detectBossHkState()` xac nhan Boss HK da chet.
  - `IDLE_COLLAPSE_MS = 45000` (45s), tam dung khi nguoi choi dang giu/keo/dieu khien (`__isUserTouching`, `_jsPointerActive`, `KeepAliveWebView.dispatchTouchEvent`).
  - **Tach nhip ve Canvas khoi dong ho logic `1.0x` (`GameScriptInjector.kt`, `GameTabManager.kt`, `GameWebViewContainer.kt`):**
    - `safeDelta` giu tran `<= 155ms` (`< 166.7ms` substep cap cua `game-loop-01.js`) voi `bgInterval = 135/125/115/95ms`. Sieu nhe tat ve Canvas (`__vlmUltraLightSkipRender`) ma KHONG bop rAF 2 FPS va KHONG mo modal `Hệ thống` (`runLowSpecSync`).
    - Multi-tab (`2x2` / `4 cot`) giam ve Canvas tab phu (`__vlmMultiTabUnselected`), `setTabUltraLight(..., false)` go `__vlm-ul-on`, `__vlm_ultra_light_css`, khoi phuc `restoreChatUi()`, bo `u20logoff`/`.quiet`, va ban `resize` + `requestAnimationFrame`.
    - `GameAutoPilot` dung `FULL_EVERY = 24L`, `220ms` stagger, va `getCachedInfo(1800)` trong `tick()`.
  - Nhanh khoi phuc `!want && prev` chi khoi phuc khi `mode === 'quest' || mode === 'dg'`, khong keos `'tower'` ve `'farm'`.
- **Chong bo sot Sat Thu & Pho Ban tren CloudPhone / 4–8 tab:**
  - Sat Thu: chi bat dau dem `stIdleSince` khi `!I._fallback && I.autoSt === true && !onBoatNow` (`75s`), dung `st_soft_skip` (`8p`), chi `stHetApi` moi ghi `stx = 1`, va `syncDailyDoneFlags()` tu go `stx` khi con luot/dang `I.sat`.
  - Pho Ban: `pb_probe` sau `32s`, `pb_soft_skip` `3p` tai moc `75s/95s`; `probeDungeonInQuestTab()` poll toi da `1200ms + 200ms`, kiem tra `hasCardMarker` & `hetCount + zeroCount >= 2` (khong khoa ngay tu 1 dong), ho tro `#actBtn`, UI2.0 `#u20menu [data-u="quest"]` (dong `#u20wx`), Legacy `[data-qt="act"]`, va nut `Vao (con X/Y luot)`.
  - Chan `I._fallback` o `troThu()`, `cheDo()` (`!forceOnlyTower`), va Buoc 4 `selectTrainingMap()`.
- **Khop nut Auto ingame & Đa thiet bi:**
  - `findGameAutoButton()` uu tien `#ctrlBtn`; `detectGameAutoState()` nhan biet trang thai tắt (`!classList.contains('on')` / `'tu dieu khien'`) la `'off'`.
  - `KeepAliveService` API 29-33 safe; `MainActivity` `onStop()` background + cutout `SHORT_EDGES`; `DeviceProfiler` phan loai `PHONE/TABLET/EMULATOR/CLOUD_PHONE` (CloudPhone giu 60 FPS toi da 4 tab, chi ha 30 FPS tu `>= 5` tab; `scheduleNextOrbitTick` giu `900ms` khi bat Leo Thap).

## 4. BAI HOC KINH NGHIEM TU CAC LOI DA MAC PHAI
1. **Khong them rule uu tien gio (`activeBossSlot`) ma quen mien tru `forceOnlyTower`, `I.dg`/`I.sat` va thao tac tay** -> gay giat nguoc tu Leo Thap ra Luyen Cong sau 1 cua.
2. **Khong ha FPS/timer qua manh tren CloudPhone ma khong kiem tra tac dong DOM tab an** -> khien render modal cham va `probeDungeonInQuestTab` doc sot.
3. **Khong khoa ca ngay (`dayAdd(..., 1)`) chi bang timeout ngan hoac co cache (`A.ttLastStState`) / 1 dong `het luot`** -> dung `soft_skip` tam thoi va chi khoa ngay khi API/toan bo card xac nhan.
4. **Khong doan selector DOM** -> doi chieu `volam-free-idle-main` (`#ctrlBtn`, `#actBtn`, `#u20menu`, `Vào (còn 2/2 lượt)`) moi lan sua UI automation.
5. **Chay day du `:app:bundleDebugClassesToRuntimeJar` + 40 unit/Robolectric tests** sau moi chinh sua truoc khi commit & push.
