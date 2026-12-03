# Архитектура LocalAgent

Принцип системы: **«Оркестратор + Микро-приложения»**. Одно ядро (Core App) и сеть изолированных лёгких модулей, каждый из которых решает одну задачу и весит < 5 МБ.

## 1. Системный контекст (C4, уровень 1)

```mermaid
flowchart TB
    U["Пользователь<br/>(текст / голос)"] --> CORE
    CORE["LocalAgent Core<br/>(ядро-оркестратор)"] -->|AccessibilityService| AND["Android OS<br/>(UI, SMS, уведомления,<br/>ContentProviders)"]
    AND -->|события контекста| CORE
    CORE <-->|IPC / AIDL| M1["OCR-модуль"]
    CORE <-->|IPC / AIDL| M2["TTS/STT-модуль"]
    CORE <-->|IPC / AIDL| M3["Парсер SMS/Уведомлений"]
    CORE <-->|IPC / AIDL| M4["Модуль управления UI"]
    CORE <-->|IPC / AIDL| MN["...новые модули"]
```

Внешнего участника «Интернет/Облако» нет: система замкнута на устройстве.

## 2. Контейнеры и компоненты ядра (C4, уровень 2)

```mermaid
flowchart TB
    subgraph CORE["Core App (процесс ядра)"]
        CHAT["Chat UI<br/>(Material You)"]
        RT["Task Router<br/>(планировщик цепочек)"]
        IE["Inference Engine<br/>(llama.cpp / SLM GGUF)"]
        CD["Context Dispatcher<br/>(Accessibility, ContentProviders)"]
        VM["Vector Memory<br/>(SQLite-VSS / Chroma mobile)"]
        TE["Trigger Engine<br/>(WorkManager / JobScheduler)"]
        AL["Action Layer<br/>(клики, ввод, Intent, ФС)"]
        PH["Plugin Host<br/>(IPC-брокер, sandbox-политики)"]
        MM["Model Manager<br/>(загрузка/выгрузка, калибровка)"]
    end

    CHAT --> RT
    RT --> IE
    IE --> RT
    RT --> PH
    PH <--> PLUG["Микро-приложения<br/>(отдельные процессы/APK)"]
    RT --> AL
    AL -->|AccessibilityService| OS["Android UI"]
    CD --> VM
    TE --> CD
    MM --> IE
    CD --> RT
```

### 2.1. Context Dispatcher (диспетчер контекста)

- Источники: `AccessibilityService` (события UI), `NotificationListenerService`, SMS/Contacts `ContentProviders`, батарея (`BatteryManager`), геопозиция (опционально), буфер обмена.
- Нормализует события в компактные «контекстные сниппеты» (≤ 200 токенов) для промпта SLM.
- Политики приватности применяются до передачи данных в LLM (см. [Настройки приватности](04-ui-ux.md)).

### 2.2. Inference Engine + Model Manager

- Запуск квантованных моделей GGUF/AWQ; бэкенды NNAPI/Vulkan/CPU (ARM NEON).
- Резидентное хранение активной модели в RAM с ленивой загрузкой; выгрузка при блокировке экрана или низком заряде (см. [Деплой моделей](06-models.md)).

### 2.3. Task Router

- Классифицирует намерение и строит **план** — цепочку/DAG шагов вида «вызов модуля», «LLM-шаг», «системное действие».
- Формат плана — JSON; предусмотрены ретраи, таймауты, circuit breaker на модуль.
- Пример плана:

```json
{
  "goal": "Скопировать код из последнего SMS банка",
  "steps": [
    { "id": "s1", "plugin": "sms-parser", "op": "search", "args": { "sender_pattern": "bank", "latest": 1 } },
    { "id": "s2", "plugin": "sms-parser", "op": "extract_code", "args": { "from": "s1" } },
    { "id": "s3", "action": "clipboard.copy", "args": { "from": "s2.code" } }
  ]
}
```

### 2.4. Vector Memory (локальный RAG)

- Эмбеддинги: multilingual-MiniLM (int8); хранение: SQLite-VSS или ChromaDB mobile.
- Запись факта — только после оценки релевантности LLM (управление памятью, ТЗ п. 4.4: агент «забывает» неважное).
- Всё шифруется (SQLCipher).

### 2.5. Plugin Host (IPC-брокер)

- Bind-сервисы модулей через AIDL; проверка подписи и capability-манифеста модуля перед привязкой.
- Выдача одноразовых «токенов доступа» к данным (например, доступ к конкретному SMS) вместо широких прав.

## 3. IPC-контракт (AIDL)

```aidl
// ILocalAgentPlugin.aidl
package ru.localagent.plugin.core;

interface ILocalAgentPlugin {
    String getPluginId();
    String getPluginVersion();
    boolean isReady();

    /** Единая точка входа: JSON-запрос -> JSON-ответ. */
    String execute(in String requestJson);

    /** Освободить RAM (выгрузить модель/кэши). */
    void release();
}
```

Формат запроса:

```json
{
  "request_id": "uuid",
  "op": "extract_code",
  "payload": { "text_ref": "mem://sms/4213" },
  "limits": { "timeout_ms": 3000, "max_mem_mb": 50 }
}
```

Формат ответа (успех):

```json
{ "request_id": "uuid", "ok": true, "result": { "code": "4821" } }
```

Формат ответа (ошибка):

```json
{ "request_id": "uuid", "ok": false, "error": { "code": "TIMEOUT", "message": "модуль не ответил за 3000 мс" } }
```

Полный контракт и требования к модулю — в [Гайде по плагинам](05-plugin-guide.md).

## 4. Сквозной сценарий: «Найди код из SMS банка и скопируй»

1. Пользователь: «Найди в чатах сообщение от банка с кодом и скопируй его».
2. Router (SLM): намерение → план `sms-parser.search → sms-parser.extract_code → clipboard.copy`.
3. Plugin Host вызывает `sms-parser` (IPC) и получает текст SMS по ссылке-референсу (без раскрытия остальных сообщений).
4. `extract_code` возвращает `{ "code": "4821" }`.
5. Action Layer копирует код в буфер; Chat UI показывает выполненные шаги цепочки.
6. Vector Memory сохраняет релевантный факт (например, «банк X присылает коды в шаблоне Y») — только если признан полезным.

## 5. Изоляция и безопасность

- Модули выполняются в отдельных процессах: падение модуля не роняет ядро.
- Подпись: ядро и официальные модули подписаны одним ключом; сторонние модули требуют явного одобрения пользователя (см. [Модули](04-ui-ux.md)).
- Хранилище: все БД — SQLCipher; настройки — EncryptedSharedPreferences; файлы — AndroidX Security.
- Сеть: в базовом APK разрешение `INTERNET` отсутствует (доказуемая приватность, ТЗ п. 5.4).
