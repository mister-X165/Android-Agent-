> **Заголовок issue:** Этап 3: Action-слой и микоприложения (недели 7–9)
> **Метка:** enhancement
>
> Текст ниже строки — вставить в поле описания issue.

---

## Цель этапа

Замкнуть цикл «план → действие → результат» и запустить первые микоприложения-плагины.

## Задачи

- [ ] Action Layer: реализация через AccessibilityNodeInfo / UI Automator, signature-permission binding
- [ ] Plugin Host: загрузка .apk-плагинов, sandbox, circuit breaker
- [ ] Микоприложение «SMS/уведомления-парсер» (< 5 МБ диск, < 50 МБ RAM, холодный старт ≤ 500 мс)
- [ ] Микоприложение OCR (Tesseract / лёгкая ONNX-модель)
- [ ] Скелеты TTS/STT (Piper / Whisper-tiny)

## Артефакты

- Plugin Host с протоколом загрузки плагинов (docs/05-plugin-guide.md)
- Два работающих микоприложения: SMS-парсер и OCR

## Definition of Done

- Сценарий «SMS-код → буфер → автозаполнение в браузере» работает end-to-end полностью офлайн
- Падение плагина не приводит к сбою ядра

## Связанные документы

- docs/02-architecture.md, docs/05-plugin-guide.md, docs/07-roadmap.md
