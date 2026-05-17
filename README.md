# gw-home-apk

`https://home.glassworld.co.kr`을 Android WebView로 여는 프로젝트입니다.

## 인증 구조

Google OAuth 로그인 화면을 WebView 내부에서 직접 띄우는 방식은 Google 정책상 차단될 수 있습니다. 이 앱은 Android Credential Manager로 Google ID 토큰을 받은 뒤, 웹 서버의 SSO 엔드포인트로 토큰을 POST합니다.

기본 POST 대상:

```text
https://home.glassworld.co.kr/api/auth/google/android
```

요청 본문:

```text
id_token=<GOOGLE_ID_TOKEN>&provider=google&source=android_webview
```

서버는 `id_token`을 검증하고 `home.glassworld.co.kr` 세션 쿠키를 설정한 뒤 로그인 완료 페이지로 리다이렉트하면 됩니다.

## 설정 필요 항목

1. Android Studio에서 `gw-home-apk` 폴더를 엽니다.
2. Firebase 콘솔에서 `google-services.json`을 내려받아 `app/`에 추가합니다.
3. `app/build.gradle`의 `com.google.gms.google-services` 플러그인 주석을 해제합니다.
4. Google Cloud Console에서 OAuth Web Client ID를 생성합니다.
5. [app/src/main/res/values/strings.xml](app/src/main/res/values/strings.xml)의 `google_server_client_id`를 실제 Web Client ID로 교체합니다.
6. 서버 SSO 경로가 다르면 `sso_post_url`을 실제 엔드포인트로 교체합니다.
7. 앱 패키지명 `com.glassworld.gwhome`과 서명 인증서 SHA-256을 확정한 뒤 `https://home.glassworld.co.kr/.well-known/assetlinks.json`에 Digital Asset Links를 배포합니다.

웹 페이지에서 네이티브 Google 로그인을 직접 호출하려면 다음 JavaScript를 사용할 수 있습니다.

```js
window.GlassWorldAndroid?.requestGoogleLogin()
```

앱은 WebView가 `https://accounts.google.com`으로 이동하려는 경우에도 네이티브 Google 로그인으로 전환합니다.
