# gw-home-apk

GlassWorld Home Android 앱 프로젝트입니다. 앱은 `https://home.glassworld.co.kr`을 Android WebView로 표시하고, Google 로그인은 WebView 내부 OAuth 대신 Android Credential Manager를 통해 처리한 뒤 웹 서버 SSO와 연동하는 구조입니다.

## 프로젝트 개요

- 앱 이름: GlassWorld Home
- 패키지명: `com.glassworld.gwhome`
- 대상 도메인: `https://home.glassworld.co.kr`
- Android 최소 버전: API 23
- Android 대상/컴파일 SDK: API 36
- 빌드 시스템: Gradle Wrapper, Android Gradle Plugin 8.13.2
- 언어: Kotlin 2.1.20

## 주요 기능

- `home.glassworld.co.kr` WebView 로딩
- JavaScript, DOM Storage, Cookie 활성화
- Android 뒤로가기 버튼과 WebView history 연동
- `accounts.google.com` 이동 감지 후 네이티브 Google 로그인으로 전환
- 웹에서 `window.GlassWorldAndroid.requestGoogleLogin()` 호출 가능
- Credential Manager 기반 Google ID 토큰 획득
- Google ID 토큰을 서버 SSO 엔드포인트로 POST
- Firebase `google-services` 플러그인 적용 준비

## 폴더 구조

```text
app/src/main/java/com/glassworld/gwhome
├── MainActivity.kt
├── auth
├── bridge
├── fcm
└── upload

app/src/main/res
├── drawable
├── layout
├── mipmap-hdpi
├── mipmap-xhdpi
├── mipmap-xxhdpi
├── mipmap-xxxhdpi
├── values
└── xml
```

## 인증 및 SSO 흐름

Google OAuth 로그인 화면을 WebView 내부에서 직접 띄우는 방식은 차단될 수 있습니다. 이 앱은 Android Credential Manager로 Google ID 토큰을 받은 뒤, 웹 서버의 Android SSO 엔드포인트로 토큰을 전달합니다.

기본 POST 대상:

```text
https://home.glassworld.co.kr/api/auth/google/android
```

요청 본문:

```text
id_token=<GOOGLE_ID_TOKEN>&provider=google&source=android_webview
```

서버는 `id_token`을 Google 공개 키로 검증하고, 유효하면 `home.glassworld.co.kr` 세션 쿠키를 설정한 뒤 로그인 완료 페이지로 리다이렉트하면 됩니다.

웹 페이지에서 네이티브 Google 로그인을 호출하려면 다음 JavaScript를 사용할 수 있습니다.

```js
window.GlassWorldAndroid?.requestGoogleLogin()
```

## 설정 필요 항목

1. Android Studio에서 이 폴더를 엽니다.
2. Firebase 콘솔에서 Android 앱을 등록합니다.
3. `google-services.json`을 다운로드해 `app/` 폴더에 추가합니다.
4. [app/build.gradle](app/build.gradle)의 `com.google.gms.google-services` 플러그인 주석을 해제합니다.
5. Google Cloud Console에서 OAuth Web Client ID를 생성합니다.
6. [app/src/main/res/values/strings.xml](app/src/main/res/values/strings.xml)의 `google_server_client_id`를 실제 Web Client ID로 교체합니다.
7. 서버 SSO 경로가 다르면 `sso_post_url`을 실제 엔드포인트로 교체합니다.
8. 앱 서명 인증서 SHA-256을 확정한 뒤 `https://home.glassworld.co.kr/.well-known/assetlinks.json`에 Digital Asset Links를 배포합니다.

## 빌드

Windows PowerShell 기준:

```powershell
$env:JAVA_HOME='C:\Users\GlassWorld\.jdks\corretto-17.0.19'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat :app:assembleDebug
```

APK 출력 위치:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Git 관리

- `.gitignore`는 Android Studio, Gradle 빌드 산출물, 로컬 SDK 설정, Firebase 설정 파일, 서명 키 파일을 제외합니다.
- `.gitattributes`는 Gradle/Kotlin/XML/Markdown 파일의 줄바꿈을 LF로 고정하고, Windows 배치 파일은 CRLF로 유지합니다.
- 커밋 메시지는 prefix는 영어, 메시지는 한글로 작성합니다.

예시:

```text
feat: 구글 로그인 SSO 연동 추가
fix: 웹뷰 뒤로가기 처리 수정
docs: Firebase 설정 안내 추가
chore: Git 속성 설정 추가
```

## 남은 외부 연동 작업

- 실제 `google_server_client_id` 입력
- `app/google-services.json` 추가
- Google Services 플러그인 활성화
- 서버의 Android SSO 엔드포인트 구현 및 검증
- Digital Asset Links 배포
- GitHub 원격 저장소 연결 및 push
