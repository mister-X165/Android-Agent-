# Минификация отключена в MVP (isMinifyEnabled = false).
# Правила для R8 зарезервированы на Этап 4:

# Сохраняем AIDL-стабы и IPC-контракты
# -keep class ru.localagent.core.api.** { *; }

# Сохраняем модели JSON-протокола (Этап 2+)
# -keep class ru.localagent.core.protocol.** { *; }
