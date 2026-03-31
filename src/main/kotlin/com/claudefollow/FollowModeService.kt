package com.claudefollow

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import java.util.concurrent.ConcurrentHashMap

@Service(Service.Level.APP)
class FollowModeService {
    @Volatile
    var isEnabled: Boolean = true // always on by default

    private val contentCache = ConcurrentHashMap<String, String>()

    fun getPreviousContent(path: String): String? = contentCache[path]

    fun cacheContent(path: String, content: String) {
        contentCache[path] = content
    }

    companion object {
        fun getInstance(): FollowModeService =
            ApplicationManager.getApplication().getService(FollowModeService::class.java)
    }
}
