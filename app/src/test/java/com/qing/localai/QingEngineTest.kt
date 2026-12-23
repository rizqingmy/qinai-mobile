package com.qing.localai

import com.qing.localai.data.OtaUpdater
import com.qing.localai.engine.QingNativeEngine
import com.qing.localai.engine.ThinkStreamParser
import com.qing.localai.model.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QingEngineTest {
    @Test
    fun thinkStreamParserHandlesSplitTagsWithoutFlicker() {
        val parser = ThinkStreamParser()
        val chunks = listOf("<th", "ink>\nStep 1: check edge case.", "\nStep 2", "</thi", "nk>\n\nFixed code: `x + 1`")
        for (c in chunks) {
            parser.feed(c)
        }
        parser.finish()

        assertEquals("Step 1: check edge case.\nStep 2", parser.thinking)
        assertEquals("Fixed code: `x + 1`", parser.answer)
        assertFalse(parser.isCurrentlyThinking)
    }

    @Test
    fun thinkStreamParserHandlesNonThinkingRoleplayDirectly() {
        val parser = ThinkStreamParser()
        parser.feed("*Kira raises an eyebrow.* ")
        parser.feed("\"Sit down.\"")
        parser.finish()

        assertEquals("", parser.thinking)
        assertEquals("*Kira raises an eyebrow.* \"Sit down.\"", parser.answer)
    }

    @Test
    fun qwen3ChatMlPromptRespectsThinkingToggle() {
        val history = listOf(ChatMessage(id = 1, isUser = true, answer = "Fix my loop"))

        val thinkPrompt = QingNativeEngine.buildQwen3ChatMlPrompt(
            systemPrompt = "You are QinAi.",
            history = history,
            enableThinking = true,
        )
        assertTrue(thinkPrompt.contains("<|im_start|>system\nYou are QinAi. /think<|im_end|>"))
        assertTrue(thinkPrompt.endsWith("<|im_start|>assistant\n"))

        val fastPrompt = QingNativeEngine.buildQwen3ChatMlPrompt(
            systemPrompt = "You are Kira.",
            history = history,
            enableThinking = false,
        )
        assertTrue(fastPrompt.contains("/no_think<|im_end|>"))
        assertTrue(fastPrompt.endsWith("<|im_start|>assistant\n<think>\n\n</think>\n\n"))
    }

    @Test
    fun otaCompareVersionsHandlesSemverAndPrerelease() {
        assertTrue(OtaUpdater.compareVersions("v1.2.0", "1.1.0") > 0)
        assertTrue(OtaUpdater.compareVersions("1.2.0-beta.2", "1.2.0-beta.1") > 0)
        assertTrue(OtaUpdater.compareVersions("1.2.0", "1.2.0-rc.1") > 0)
        assertEquals(0, OtaUpdater.compareVersions("v1.1.0", "1.1.0"))
        assertTrue(OtaUpdater.compareVersions("1.0.9", "1.1.0") < 0)
    }
}
