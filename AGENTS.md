# Võ Lâm Idle Android (`volam-idle-TEST` / `Android pages.dev`)

Ứng dụng Android Kotlin + Jetpack Compose đa tab WebView cho Võ Lâm Idle (`applicationId = com.aistudio.volamidle.qkrvtp`, hiện tại `versionName = 5.5.19` / `5.5.19-test`, `minSdk = 24`, `targetSdk = 36`).

## Cấu trúc chính
- `app/src/main/java/com/example/`:
  - `GameAutoPilot.kt`: Lõi `BOOTSTRAP_JS` & logic vòng lặp `tick()` / `cheDo()` / `troThu()`.
  - `GameScriptInjector.kt`: Cầu nối JS, đăng nhập & kiểm soát Canvas/rAF.
  - `GameTabManager.kt`, `GameWebViewContainer.kt`, `AutoConfigDialog.kt`: Quản lý đa tab WebView & giao diện cấu hình.
- `HANDOFF_ANTIGRAVITY.md`: Tài liệu bàn giao chi tiết các tính năng & ràng buộc phải bảo lưu (đọc trước khi sửa logic AutoPilot).
- `.github/workflows/main.yml`: CI build APK Release ký keystore & phát hành tag `v<versionName>`.
- Repo webgame tham chiếu DOM (~70% tương đồng): `D:\src vlidle\volam-free-idle-main`.

## Lệnh build & test local (Windows)
- Do đường dẫn có dấu (`Võ Lâm`), biên dịch & chuẩn bị jar kiểm thử:
  `.\gradlew :app:compileReleaseKotlin :app:compileDebugUnitTestKotlin :app:bundleDebugClassesToRuntimeJar --offline --no-daemon`
- Chạy đủ 5 bộ test (`ExampleUnitTest`, `TabLayoutPlanTest`, `AutoPilotAndOptTest`, `UpdateRulesTest`, `ExampleRobolectricTest`) qua `JUnitCore` với classpath tương đối từ thư mục `app/`.

## Quy ước & lưu ý an toàn
- **Git remotes:** `upstream` (`binhdvk29-hub/clien-volamidle.git`), `test` (`binhdvk29-hub/tool-test.git` — không tự ý ghi đè).
- **Không sửa `signingConfigs`** trong `app/build.gradle.kts`; **không `git add .agent/` hay `.gemini/`**.
- Khi sửa `GameAutoPilot.kt`: luôn kiểm tra cân bằng ngoặc `{ == }` và tổng số chuỗi `"""` là số chẵn trước khi commit.
- Không đoán selector DOM; luôn đối chiếu với repo tham chiếu (`#ctrlBtn`, `#actBtn`, `#u20menu`).
