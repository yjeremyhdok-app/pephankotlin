# PEPHAN — Kotlin / Jetpack Compose Workspace

Workspace Android độc lập (tách khỏi web app `artifacts/pephan/`).

- **Entry point**: `app/src/main/java/com/yjorimhdok/pephan/MainActivity.kt` → `PephanApp(...)` trong `App.kt`
- **Package**: `com.yjorimhdok.pephan`
- **Stack**: Kotlin `2.1.21`, Jetpack Compose (BOM `2025.05.00`), Material 3, Gradle `8.14.3`, AGP `8.13.0`, Java `21`, `minSdk 24` / `compileSdk 36`

## Cách mở và chạy review UI

1. Mở trực tiếp thư mục `artifacts/pephan-kotlin/` trong **Android Studio**.
2. Chờ Gradle Sync hoàn tất.
3. Chạy trên emulator hoặc máy thật (hoặc build bằng `./gradlew assembleDebug`).
