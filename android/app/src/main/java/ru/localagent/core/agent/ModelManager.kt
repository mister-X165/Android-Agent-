package ru.localagent.core.agent

/**
 * Заготовка Model Manager (Этап 2, см. docs/06-models.md).
 * Отвечает за жизненный цикл локальной SLM: выбор тира, загрузка GGUF,
 * выгрузка при блокировке экрана / низком заряде батареи.
 */
object ModelManager {

    enum class ModelTier(val approxRamMb: Int) {
        BASE(60),       // Qwen2.5-0.5B Q4_0 (40-60 МБ) — поставляется с базовым APK
        MID(1024),      // Qwen2.5-1.5B Q4_K_M — <=1 ГБ RAM, класс устройств Mid
        FLAGSHIP(2048)  // Qwen2.5-3B Q4_K_M — только флагманские устройства
    }

    var activeTier: ModelTier? = null
        private set

    fun isModelLoaded(): Boolean = activeTier != null

    fun selectTier(tier: ModelTier) {
        // TODO(Этап 2): реальная загрузка GGUF через llama.cpp / MediaPipe LLM Inference
        activeTier = tier
    }

    fun unload() {
        // TODO(Этап 2): вызывать из Trigger Engine при ACTION_SCREEN_OFF / BATTERY_LOW
        activeTier = null
    }
}
