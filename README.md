# 나만의 루틴

<img src="docs/icon.png" width="96" alt="">

조건(트리거)이 맞으면 휴대폰이 알아서 움직이는 Android 루틴 앱이에요. 루틴은 직접 만든 카테고리(🚗 운전, 🏠 집 …)별로 정리돼요.

- **트리거**: 블루투스 기기 연결/해제, 특정 시각, 와이파이 연결/해제, 충전 시작/해제
- **조건**: 시간대, 요일, 하루 한 번만
- **동작**: 유튜브 오늘 영상 재생(설치된 유튜브 앱 = 내 계정·프리미엄), 앱 실행, 링크 열기, 소리 모드, 미디어 볼륨, 알림

<img src="docs/screens/1-main.png" width="280" alt="루틴 목록"> <img src="docs/screens/4-main-dark.png" width="280" alt="다크 모드"> <img src="docs/screens/3-categories.png" width="280" alt="카테고리 편집">

## 설치와 업데이트

[Releases](../../releases/latest)에서 `DriveRoutine.apk`를 받아 설치해요.
그다음부터는 앱을 열면 새 버전이 있을 때 **새 버전 내려받기** 버튼이 나타나요. 앱이 직접 설치하지 않고 브라우저로 내려받아 Android 설치 화면으로 넘겨줘요.

Play 스토어 내부 테스트로 올리는 방법은 [docs/PLAY_STORE.md](docs/PLAY_STORE.md)에 있어요.
개인정보처리방침: [docs/privacy.md](docs/privacy.md)

## 빌드 종류

| 종류 | 파일 | 업데이트 |
|---|---|---|
| `github` | `DriveRoutine.apk` | 앱이 GitHub 릴리스를 확인해 브라우저로 내려받기 |
| `play` | `DriveRoutine-play.aab` | Play 스토어가 자동 업데이트 (앱 안 업데이트 확인 없음) |

## 자동 빌드

`main` 브랜치에 푸시하면 GitHub Actions(`.github/workflows/release.yml`)가 APK를 빌드해
`v<번호>` 릴리스로 APK와 AAB를 함께 올려요. 저장소 Secrets에 다음 두 값이 있어야 해요.

| Secret | 내용 |
|---|---|
| `KEYSTORE_BASE64` | 서명 키(`driveroutine.jks`)를 base64로 바꾼 값 |
| `KEYSTORE_PASSWORD` | 서명 키 비밀번호 |

서명 키는 저장소에 올리지 않아요. 키가 바뀌면 기존 앱 위에 업데이트를 설치할 수 없어요.

## 화면 미리보기

`ScreenshotTest`가 Robolectric으로 화면을 그려 `app/build/screens`에 PNG로 저장해요.

```bash
./gradlew testPlayReleaseUnitTest
```

## 로컬 빌드

```bash
./gradlew assembleGithubRelease bundlePlayRelease -PkeystorePassword=<비밀번호>
```

`keystore/driveroutine.jks`가 있어야 해요. Android SDK 경로는 `local.properties`의 `sdk.dir`로 지정해요.

## 발자국 감옥 (게임)

`footprint` 모듈은 루틴 앱과 별개인 게임 앱이에요. 게임은 `footprint/src/main/assets`에 있고, 인터넷 없이 동작해요.

```bash
./gradlew :footprint:assembleDebug
```

시험용 APK는 `footprint/build/outputs/apk/debug`에 생기고, 앱 ID 끝에 `.test`가 붙어요. `debug.keystore`는 시험용 공용 키라서 스토어 출시에는 쓰지 않아요.
