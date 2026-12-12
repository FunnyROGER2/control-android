# Control Android

Клиент для [Keenetic Control](https://github.com/FunnyROGER2/control): быстрые кнопки, WebView-панель и виджет на рабочий стол.

## Возможности

- Главный экран — нативные кнопки (Xray, Bridge, NFQWS, Services)
- Вкладка «Панель» — WebView на `http://<router>:8788`
- Настройки — base URL и **два независимых списка** видимых кнопок (приложение / виджет); по умолчанию все
- Виджет — до 16 кнопок по выбранному набору
- Доступ: проверка `GET /health` (нужен Wi‑Fi роутера). На сервере включите `TRUST_LAN=1`

## Установка через Komi Store

1. Установите [Komi Store](https://f-droid.org/packages/zed.rainxch.githubstore/)
2. Войдите в GitHub (OAuth / device flow) или добавьте PAT с доступом к этому **приватному** репозиторию
3. Найдите репозиторий `FunnyROGER2/control-android` (или вставьте URL) → Install latest release
4. Для обновлений привяжите установленное приложение к репо (Link / Track)

Релизы публикуются как GitHub Releases с прикреплённым `.apk`.

## Сборка локально

Нужны JDK 17 и Android SDK.

```bash
./gradlew :app:assembleRelease
# APK: app/build/outputs/apk/release/
```

CI: GitHub Actions `.github/workflows/release.yml` — по тегу `v*` или `workflow_dispatch`.

Подпись: сейчас release APK **unsigned** (удобно для sideload через Komi после ручной подписи debug-ключом или установки через `adb install` с выравниванием). Для воспроизводимых обновлений добавьте secrets `ANDROID_KEYSTORE_*` и шаг `sign`.

> На практике для sideload без Play Store обычно собирают **signed** APK. Первый релиз можно подписать debug-ключом в CI — см. workflow ниже при необходимости.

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
