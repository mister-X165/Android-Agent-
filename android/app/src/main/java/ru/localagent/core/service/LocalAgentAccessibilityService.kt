package ru.localagent.core.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Заготовка Action Layer (Этап 3, см. docs/02-architecture.md и docs/04-ui-ux.md).
 * Полноценная автоматизация UI (AccessibilityNodeInfo, UI Automator)
 * реализуется на Этапе 3. Служба активируется пользователем вручную
 * в настройках специальных возможностей.
 */
class LocalAgentAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // TODO(Этап 3): маршрутизация событий в Context Dispatcher
    }

    override fun onInterrupt() {
        // no-op
    }
}
