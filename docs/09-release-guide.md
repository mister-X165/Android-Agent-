# 09 — Сборка APK и выпуск релизов

## 0. Активация CI (один раз, 1 минута)

Готовый workflow лежит в [templates/release-workflow.yml](../templates/release-workflow.yml).
GitHub не позволяет создавать файлы в `.github/workflows/` программно из этого плагина,
поэтому скопируйте его содержимое в новый файл:

1. Откройте репозиторий → **Add file** → **Create new file**.
2. Введите имя: `.github/workflows/release.yml` (папки создадутся автоматически).
3. Вставьте содержимое из `templates/release-workflow.yml`.
4. **Commit changes**.

## 1. Как это работает

После активации релизы автоматизированы через GitHub Actions:

| Событие | Что происходит |
|---|---|
| Пуш тега `v*` (например `v0.1.0`) | CI собирает APK, создаёт релиз (если его нет) и прикрепляет `LocalAgent-<версия>.apk` к релизу |
| Публикация релиза в UI GitHub с новым тегом `v*` | То же самое (тег пушится GitHub при публикации) |
| Ручной запуск (Actions → Release APK → Run workflow) | APK собирается и публикуется как артефакт workflow, без создания релиза |

## 2. Как выпустить релиз — 2 минуты

### Вариант A — через веб-интерфейс (рекомендуется)

1. Откройте репозиторий → **Releases** → **Draft a new release**.
2. **Choose a tag** → введите `v0.1.0` → **Create new tag on publish**.
3. Заголовок: `LocalAgent v0.1.0`, описание — краткое резюме изменений (можно оставить пустым, notes сгенерируются автоматически).
4. Нажмите **Publish release**.
5. Откройте вкладку **Actions** — workflow `Release APK` соберёт приложение (~3–6 минут).
6. Когда workflow станет зелёным, APK `LocalAgent-0.1.0.apk` появится в разделе **Assets** релиза.

### Вариант B — через git

```bash
git tag v0.1.0
git push origin v0.1.0
```

Релиз будет создан автоматически и заполнен APK.

## 3. Что внутри APK (базовая сборка)

- Ядро: `MainActivity`, заготовки Task Router и Model Manager
- AIDL-контракт `ILocalAgentPlugin` для будущих микоприложений (docs/05)
- Служба специальных возможностей — заготовка Action Layer (Этап 3)
- **Разрешение `INTERNET` отсутствует** — исходящий трафик технически невозможен (NFR-7)
- Подпись: debug-ключ (см. п. 5)
- minSdk 28 (Android 9.0), targetSdk 34, версия APK = тегу релиза (`v0.1.0` → `0.1.0`)

## 4. Локальная сборка (без CI)

Требования: JDK 17, Android SDK (API 34).

```bash
cd android
gradle assembleRelease          # если установлен Gradle 8.9
# или сгенерируйте wrapper и используйте ./gradlew
gradle wrapper --gradle-version 8.9
./gradlew assembleRelease
```

APK: `app/build/outputs/apk/release/app-release.apk`.

## 5. Установка на устройство

```bash
adb install LocalAgent-0.1.0.apk
```

или через файловый менеджер (потребуется разрешить установку из неизвестных источников). Требование: Android 9.0+.

## 6. Подпись релиза

MVP-сборки подписываются debug-ключом Gradle — этого достаточно для личного тестирования и подтверждения работоспособности CI.

Для публичного релиза (Этап 5) добавьте в **Settings → Secrets and variables → Actions**:

| Secret | Содержимое |
|---|---|
| `KEYSTORE_BASE64` | Release-keystore в base64 |
| `KEYSTORE_PASSWORD` | Пароль keystore |
| `KEY_ALIAS` | Alias ключа |
| `KEY_PASSWORD` | Пароль ключа |

и шаг подписи в workflow (будет добавлен в рамках Этапа 5).

## 7. Версионирование

- `versionName` берётся из тега (`v0.1.0` → `0.1.0`); локальная сборка — `0.1.0`
- Схема тегов: SemVer — `vMAJOR.MINOR.PATCH`
- `versionCode` фиксирован `1` до Этапа 5 (потом — автоинкремент из номера сборки CI)

## 8. Устранение неполадок

| Проблема | Решение |
|---|---|
| Workflow не запускается | Убедитесь, что файл находится именно в `.github/workflows/release.yml` (см. п. 0), а не в `templates/` |
| Сборка упала | Вкладка **Actions** → упавший запуск → лог шага `Build release APK` |
| APK не появился в релизе | Проверьте шаг `Attach APK to GitHub Release`; перезапустите workflow кнопкой **Re-run** |
| Нужен APK без релиза | **Actions → Release APK → Run workflow** → заберите артефакт `LocalAgent-apk` |
| Устройство не ставит APK | Проверьте Android ≥ 9.0; при обновлении поверх другой подписи — удалить старую версию |
