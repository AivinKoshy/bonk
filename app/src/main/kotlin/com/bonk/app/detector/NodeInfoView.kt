package com.bonk.app.detector

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Abstraction over AccessibilityNodeInfo for safe traversal and comprehensive unit testing.
 */
interface NodeInfoView {
    val viewId: String?
    val text: CharSequence?
    val contentDescription: CharSequence?
    val isSelected: Boolean
    val childCount: Int
    fun getChild(index: Int): NodeInfoView?
}

/**
 * Production implementation backed by Android's AccessibilityNodeInfo.
 * Defensive getters prevent IPC Binder / stale node crashes.
 */
class RealNodeInfoView(private val node: AccessibilityNodeInfo) : NodeInfoView {
    override val viewId: String?
        get() = try { node.viewIdResourceName } catch (_: Exception) { null }

    override val text: CharSequence?
        get() = try { node.text } catch (_: Exception) { null }

    override val contentDescription: CharSequence?
        get() = try { node.contentDescription } catch (_: Exception) { null }

    override val isSelected: Boolean
        get() = try { node.isSelected } catch (_: Exception) { false }

    override val childCount: Int
        get() = try { node.childCount } catch (_: Exception) { 0 }

    override fun getChild(index: Int): NodeInfoView? {
        val child = try { node.getChild(index) } catch (_: Exception) { null } ?: return null
        return RealNodeInfoView(child)
    }
}
