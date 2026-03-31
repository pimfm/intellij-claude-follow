package com.claudefollow

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import java.util.concurrent.ConcurrentHashMap

@Service(Service.Level.APP)
@State(name = "ClaudeFollowSettings", storages = [Storage("claude-follow.xml")])
class FollowModeService : PersistentStateComponent<FollowModeService.State> {

    data class State(
        var enabled: Boolean = true,
        var highlightDurationSeconds: Int = 5
    )

    private var persistedState = State()
    private val contentCache = ConcurrentHashMap<String, String>()

    var isEnabled: Boolean
        get() = persistedState.enabled
        set(value) { persistedState = persistedState.copy(enabled = value) }

    var highlightDurationSeconds: Int
        get() = persistedState.highlightDurationSeconds
        set(value) { persistedState = persistedState.copy(highlightDurationSeconds = value.coerceIn(1, 60)) }

    override fun getState(): State = persistedState

    override fun loadState(state: State) {
        persistedState = state
    }

    fun getPreviousContent(path: String): String? = contentCache[path]

    fun cacheContent(path: String, content: String) {
        contentCache[path] = content
    }

    companion object {
        fun getInstance(): FollowModeService =
            ApplicationManager.getApplication().getService(FollowModeService::class.java)
    }
}
