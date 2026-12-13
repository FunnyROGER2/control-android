# Control Android

Клиент для [Keenetic Control](https://github.com/FunnyROGER2/control): быстрые кнопки, WebView-панель и виджет на рабочий стол.

## Возможности

- Главный экран — нативные кнопки (Xray, Bridge, NFQWS, Services)
- Вкладка «Панель» — WebView на `http://<router>:8788`
- Настройки — base URL и **два независимых списка** видимых кнопок (приложение / виджет); по умолчанию все
- Виджет — вертикальный список кнопок с группами по цвету, иконками и подтверждением
- Доступ: проверка `GET /health` (нужен Wi‑Fi роутера). На сервере включите `TRUST_LAN=1`

## Установка через Komi Store

1. Установите [Komi Store](https://f-droid.org/packages/zed.rainxch.githubstore/)
2. Найдите репозиторий `FunnyROGER2/control-android` (или вставьте URL) → Install latest release
3. Для обновлений привяжите установленное приложение к репо (Link / Track)

Релизы публикуются как GitHub Releases с прикреплённым `.apk`.

## Сборка локально

Нужны JDK 17 и Android SDK.

```bash
./gradlew :app:assembleRelease
# APK: app/build/outputs/apk/release/
```

CI: GitHub Actions `.github/workflows/release.yml` — по тегу `v*` или `workflow_dispatch`.

Подпись: CI подписывает APK. Для стабильных обновлений без переустановки задайте secrets:

- `ANDROID_KEYSTORE_BASE64` — keystore в base64 (`base64 -w0 release.jks`)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Без secrets CI держит keystore в Actions cache (ключ `control-android-release-keystore-v1`).

## Настройка роутера

В `/opt/control/config.env`:

```
TRUST_LAN=1
```

Затем:

```sh
/opt/etc/init.d/S99control restart
```

Без этого WebView упрётся в `/login`, а кнопки/виджет получат `401`.

## URL по умолчанию

`http://192.168.1.1:8788` — измените в Настройках, если другой IP/порт.
