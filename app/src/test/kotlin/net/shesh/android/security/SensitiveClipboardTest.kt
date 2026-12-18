package net.shesh.android.security

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SensitiveClipboardTest {
    private val scope = TestScope(StandardTestDispatcher())
    private val system = MemoryClipboard()
    private var seconds: Int? = CLEAR_SECONDS
    private val clipboard = SensitiveClipboard(system, scope, { scope.testScheduler.currentTime }) { seconds }

    @Test
    fun aCopiedCodeIsErasedAfterTheChosenTime() {
        clipboard.copy(CODE)
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS - 1)
        scope.runCurrent()
        assertEquals(CODE, system.readText())
        scope.advanceTimeBy(2)
        scope.runCurrent()
        assertNull(system.readText())
    }

    @Test
    fun somethingElseCopiedLaterIsLeftAlone() {
        clipboard.copy(CODE)
        system.copy(OTHER)
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS + 1)
        scope.runCurrent()
        assertEquals(OTHER, system.readText())
    }

    @Test
    fun aNewCopyRestartsTheTimer() {
        clipboard.copy(CODE)
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS - 1)
        clipboard.copy(OTHER)
        scope.advanceTimeBy(2)
        scope.runCurrent()
        assertEquals(OTHER, system.readText())
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS)
        scope.runCurrent()
        assertNull(system.readText())
    }

    @Test
    fun nothingIsErasedWhenClearingIsOff() {
        seconds = null
        clipboard.copy(CODE)
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS * 10)
        scope.runCurrent()
        assertEquals(CODE, system.readText())
    }

    @Test
    fun aCodeLeftWhileTheAppWasInTheBackgroundIsErasedOnReturn() {
        clipboard.copy(CODE)
        system.focused = false
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS + 1)
        scope.runCurrent()
        system.focused = true
        assertEquals(CODE, system.readText())
        clipboard.clearIfExpired()
        assertNull(system.readText())
    }

    @Test
    fun returningBeforeTheTimeIsUpKeepsTheCode() {
        clipboard.copy(CODE)
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS - 1)
        clipboard.clearIfExpired()
        assertEquals(CODE, system.readText())
    }

    @Test
    fun somethingElseCopiedInAnotherAppIsLeftAloneOnReturn() {
        clipboard.copy(CODE)
        system.focused = false
        scope.advanceTimeBy(CLEAR_SECONDS * MILLIS + 1)
        scope.runCurrent()
        system.focused = true
        system.copy(OTHER)
        clipboard.clearIfExpired()
        assertEquals(OTHER, system.readText())
    }

    private class MemoryClipboard : ClipboardAccess {
        private var text: String? = null
        var focused = true

        override fun copy(text: String) {
            this.text = text
        }

        override fun readText(): String? = text.takeIf { focused }

        override fun clear() {
            text = null
        }
    }

    private companion object {
        const val CLEAR_SECONDS = 30
        const val MILLIS = 1000L
        const val CODE = "123456"
        const val OTHER = "654321"
    }
}
