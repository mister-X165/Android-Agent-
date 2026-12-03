# Гайд разработчика плагинов (микро-приложений)

Микро-приложение — изолированный компонент (< 5 МБ на диске, < 50 МБ ОЗУ), решающий одну задачу и подключаемый к ядру через AIDL.

## 1. Требования к модулю

| Параметр | Ограничение |
|---|---|
| Размер APK | < 5 МБ |
| ОЗУ в фоне | < 50 МБ |
| Холодный старт до `isReady() == true` | ≤ 500 мс (без модели) / ≤ 3 с (с моделью) |
| Минимальный API | 28 |
| Сеть | Запрещена (исключений в базовом комплекте нет) |

## 2. Структура модуля

```text
sms-parser/
  AndroidManifest.xml        # сервис + permission уровня signature
  plugin.json                # манифест возможностей
  src/...                    # реализация
  assets/...                 # модели/словари, если нужны
```

plugin.json:

```json
{
  "id": "sms-parser",
  "name": "Парсер SMS/Уведомлений",
  "version": "1.0.0",
  "min_core_version": "0.3.0",
  "ops": ["search", "extract_code", "extract_amounts", "extract_contacts"],
  "resources": { "max_mem_mb": 50, "timeout_ms": 3000 },
  "data_access": ["sms.read", "notifications.read"],
  "entry": "ru.localagent.plugin.sms.ParserService"
}
```

## 3. Манифест и сервис

```xml
<permission android:name="ru.localagent.permission.BIND_PLUGIN"
            android:protectionLevel="signature" />

<service android:name=".ParserService"
         android:exported="true"
         android:process=":plugin_sms">
    <intent-filter>
        <action android:name="ru.localagent.plugin.BIND" />
    </intent-filter>
    <meta-data android:name="ru.localagent.plugin.manifest"
               android:resource="@xml/plugin" />
</service>
```

- Ядро биндится только при наличии signature-разрешения: модуль не может быть вызван посторонними приложениями.
- Отдельный процесс (`:plugin_sms`) изолирует падения и потребление RAM.

## 4. AIDL-контракт

Скопируйте `ILocalAgentPlugin.aidl` из ядра (см. [Архитектура, п. 3](02-architecture.md#3-ipc-контракт-aidl)). Скелет реализации:

```kotlin
class ParserService : Service() {
    private val binder = object : ILocalAgentPlugin.Stub() {
        override fun getPluginId() = "sms-parser"
        override fun getPluginVersion() = "1.0.0"
        override fun isReady() = parser.initialized

        override fun execute(requestJson: String): String {
            val req = Request.fromJson(requestJson)
            return try {
                Response.ok(req.id, parser.run(req))
            } catch (e: TimeoutException) {
                Response.err(req.id, "TIMEOUT", "превышен лимит 3000 мс")
            } catch (e: Exception) {
                Response.err(req.id, "INTERNAL", e.message ?: "unknown")
            }
        }

        override fun release() { parser.freeCache() }
    }

    override fun onBind(intent: Intent?) = binder
}
```

## 5. Правила протокола

- Один `op` = одно атомарное действие; композиция шагов — на стороне Router ядра.
- Большие данные передаются по ссылкам (`mem://sms/4213`, `content://...`), а не копируются в JSON.
- Коды ошибок: `TIMEOUT`, `NO_CAPABILITY`, `INVALID_REQUEST`, `RESOURCE_LIMIT`, `INTERNAL`.
- Превышение `limits.timeout_ms`: ядро разрывает вызов и помечает шаг как ошибочный — модуль не должен «висеть» дольше лимита.

## 6. Жизненный цикл

```text
bind -> lazy init -> ready -> [execute...] -> release() -> unbind -> процесс может быть убит ОС
```

- Ядро вызывает `release()` перед unbind при неактивности > 5 минут или по `onTrimMemory`.
- Модуль не держит Foreground Service: долгие задачи — через обратный вызов ядра в очередь WorkManager.

## 7. Публикация модуля

1. Собрать APK, проверить бюджеты (размер/RAM) скриптом `plugin-check`.
2. Подписать ключом разработчика; для официального каталога — релизным ключом ядра.
3. Добавить запись в локальный каталог экрана «Модули» (metadata: id, версия, sha256, capabilities).
4. Прогнать контрактные тесты: `plugin-tester` — автопрогон не менее 20 запросов по каждому `op`.

## 8. Чек-лист ревью модуля

- [ ] plugin.json полный, ops соответствуют реализации
- [ ] Бюджеты RAM/размер соблюдены, замер приложен
- [ ] Нет сетевых разрешений
- [ ] Ошибки возвращаются по схеме, без падения процесса
- [ ] `release()` реально освобождает память
- [ ] Данные передаются по ссылкам, не дублируются
