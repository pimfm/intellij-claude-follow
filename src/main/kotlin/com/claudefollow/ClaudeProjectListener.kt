package com.claudefollow

import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManagerListener
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.util.messages.MessageBusConnection
import java.util.concurrent.ConcurrentHashMap

class ClaudeProjectListener : ProjectManagerListener {
    private val connections = ConcurrentHashMap<String, MessageBusConnection>()

    override fun projectOpened(project: Project) {
        val key = project.basePath ?: project.name
        val connection = project.messageBus.connect()
        connection.subscribe(VirtualFileManager.VFS_CHANGES, ClaudeBulkFileListener(project))
        connections[key] = connection
    }

    override fun projectClosing(project: Project) {
        val key = project.basePath ?: project.name
        connections.remove(key)?.disconnect()
    }
}
