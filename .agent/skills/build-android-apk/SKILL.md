---
name: build-android-apk
description: Code, sửa lỗi Gradle, ký Keystore và build file .apk qua GitHub Actions hoặc local.
---

# Quy trình Build Android (.apk)
- Kiểm tra `versionCode` (tăng dần) và `versionName` trước khi build.
- GitHub Actions: Luôn chạy `chmod +x gradlew`, dùng JDK 17, giải mã Keystore (.jks) từ Secrets để ký bản Release (hỗ trợ cài đè in-place) và đẩy `.apk` lên Releases.
- Khi lỗi build: Đọc đúng dòng lỗi trong log, sửa trực tiếp file cấu hình, không giải thích thừa.
