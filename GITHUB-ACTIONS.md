# GitHub Actions 빌드

이 프로젝트에는 `.github/workflows/android-build.yml` 워크플로가 포함되어 있습니다.

## 실행 방법
1. ZIP 압축을 풉니다.
2. 압축 해제된 `EnhancementEffectGame-v0.1.4-20270101` 폴더 안의 파일과 폴더를 GitHub 저장소 최상위에 올립니다. `.github` 폴더도 반드시 포함해야 합니다.
3. GitHub 저장소의 **Actions** 탭을 엽니다.
4. `Android Build` 워크플로를 선택하고 **Run workflow**를 누릅니다. `main` 또는 `master` 브랜치에 push해도 자동 실행됩니다.
5. 빌드가 성공하면 실행 결과 페이지 아래쪽 **Artifacts**에서 `EnhancementEffectGame-v0.1.4-debug-apk`를 다운로드합니다.
6. 다운로드한 ZIP을 풀면 `app-debug.apk`가 있습니다.

워크플로는 JDK 17, Android SDK Platform 35, Gradle 8.9 환경에서 `:app:assembleDebug`를 실행합니다. 이 파일은 디버그 APK를 생성하며, 서명된 배포용 릴리스 APK/AAB는 별도 서명 설정이 필요합니다.
