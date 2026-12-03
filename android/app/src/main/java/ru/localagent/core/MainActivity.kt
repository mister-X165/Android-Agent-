package ru.localagent.core

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import ru.localagent.core.agent.ModelManager
import ru.localagent.core.agent.TaskRouter

/**
 * Точка входа ядра LocalAgent (MVP-сборка, Этап 1).
 * Полноценный чат-интерфейс подключается на Этапе 2 (см. docs/04-ui-ux.md).
 */
class MainActivity : AppCompatActivity() {

    private val taskRouter = TaskRouter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val versionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrDefault("?")

        val plan = taskRouter.plan("ping")
        val modelState = if (ModelManager.isModelLoaded()) "загружена" else "не загружена"

        findViewById<TextView>(R.id.status_text).text =
            getString(R.string.status_ready, versionName, modelState, plan.steps.size)
    }
}
