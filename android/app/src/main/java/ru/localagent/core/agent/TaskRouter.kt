package ru.localagent.core.agent

/**
 * Заготовка Task Router (Этап 2, см. docs/02-architecture.md).
 * Разбирает запрос пользователя и строит план действий (JSON-план).
 */
data class TaskPlan(val steps: List<Step>) {
    data class Step(val action: String, val payload: String)
}

class TaskRouter {

    fun plan(userRequest: String): TaskPlan {
        // TODO(Этап 2): интеграция с Inference Engine и Vector Memory (RAG)
        return TaskPlan(
            steps = listOf(TaskPlan.Step(action = "respond", payload = userRequest))
        )
    }
}
