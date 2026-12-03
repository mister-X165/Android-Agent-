package ru.localagent.core.api;

/**
 * Контракт IPC между ядром LocalAgent и микоприложениями.
 * См. docs/02-architecture.md (раздел IPC) и docs/05-plugin-guide.md.
 *
 * Обмен: JSON-запрос -> JSON-ответ с кодами ошибок
 * (TIMEOUT, NO_CAPABILITY, INVALID_REQUEST, RESOURCE_LIMIT, INTERNAL).
 * Большие данные передаются по ссылке (content://..., mem://...), не копируются в JSON.
 */
interface ILocalAgentPlugin {
    String getPluginId();
    String getPluginVersion();
    boolean isReady();
    String execute(in String requestJson);
    void release();
}
