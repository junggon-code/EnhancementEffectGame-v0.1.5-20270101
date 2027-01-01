# 빌드 안내서 — Enhancement Effect Game v0.1.4

## 준비물
- Windows 10/11 64-bit
- Android Studio (Jellyfish 이상 권장)
- Android SDK Platform 35 및 Build Tools (Android Studio SDK Manager에서 설치)
- JDK 17 (Android Studio 내장 JBR 17 사용 가능)
- 최초 빌드 시 인터넷 연결 (Gradle 및 Maven 의존성 다운로드)

## Android Studio에서 빌드
1. ZIP 압축을 해제합니다.
2. Android Studio → **Open** → `EnhancementEffectGame-v0.1.4-20270101` 폴더를 선택합니다.
3. SDK 라이선스 및 필요한 구성요소 설치를 승인합니다.
4. Gradle Sync가 끝나면 Build → Build Bundle(s) / APK(s) → Build APK(s)를 선택합니다.
5. APK 출력 위치: `app/build/outputs/apk/debug/app-debug.apk`

## 명령줄 빌드 (Windows)
- `build-debug.bat` 실행: 디버그 APK 생성
- `build-release-unsigned.bat` 실행: 서명 전 릴리스 APK 생성

`gradlew.bat`는 Gradle Wrapper JAR에 의존하지 않는 부트스트랩 스크립트입니다. Gradle 8.9 배포본을 `%USERPROFILE%\.gradle\bootstrap`에 최초 1회 다운로드한 뒤 Gradle 명령을 실행합니다. 최초 실행에는 인터넷 연결이 필요합니다.

## APK 경로
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release (unsigned): `app/build/outputs/apk/release/app-release-unsigned.apk`

## 주의
- 이 패키지에는 APK가 미리 포함되어 있지 않습니다. 위 절차로 사용자의 Android SDK 환경에서 생성합니다.
- Release APK는 배포 전에 개인 키로 서명해야 합니다.
- 이 환경에서는 Android SDK/Gradle을 실행할 수 없어 실제 APK 생성 및 기기 검증을 수행하지 못했습니다.
