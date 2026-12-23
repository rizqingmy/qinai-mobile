package com.qing.localai

import com.qing.localai.companion.CompanionToolParser
import com.qing.localai.data.OtaUpdater
import com.qing.localai.engine.QingNativeEngine
import com.qing.localai.engine.ThinkStreamParser
import com.qing.localai.model.BuiltInData
import com.qing.localai.model.ChatMessage
import com.qing.localai.ui.theme.QinThemeSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
        parser.feed("*Keqing raises an eyebrow.* ")
        parser.feed("\"Don't procrastinate.\"")
        parser.finish()

        assertEquals("", parser.thinking)
        assertEquals("*Keqing raises an eyebrow.* \"Don't procrastinate.\"", parser.answer)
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
            systemPrompt = "You are Keqing.",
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
        assertEquals(0, OtaUpdater.compareVersions("v1.2.0", "1.2.0"))
        assertTrue(OtaUpdater.compareVersions("1.0.9", "1.2.0") < 0)
    }

    @Test
    fun companionToolParserExtractsEmotionAndStripsTag() {
        val raw = """Hmph! Don't get the wrong idea~ <companion_tool>{"emotion":"blush","motion":"shy","subtitle":"Hmph! Don't get the wrong idea~"}</companion_tool>"""
        val (clean, reaction) = CompanionToolParser.extract(raw)
        assertEquals("Hmph! Don't get the wrong idea~", clean)
        assertNotNull(reaction)
        assertEquals("blush", reaction!!.emotion)
        assertEquals("shy", reaction.motion)
    }

    @Test
    fun singleFileThemeJsonRoundTripWorks() {
        val sample = """
            {
              "name": "Keqing Electro Night",
              "isDark": true,
              "isGlass": true,
              "bg": "#0F0D1A",
              "surface": "#1A172B",
              "accent": "#B9A6F7"
            }
        """.trimIndent()
        val parsed = QinThemeSerializer.parse(sample).getOrThrow()
        assertEquals("Keqing Electro Night", parsed.name)
        val colors = QinThemeSerializer.toColors(parsed)
        val exported = QinThemeSerializer.export(parsed.name, colors)
        val reparsed = QinThemeSerializer.parse(exported).getOrThrow()
        assertEquals("Keqing Electro Night", reparsed.name)
        assertEquals("#B9A6F7", reparsed.accent)
    }

    @Test
    fun builtInRosterIncludesAll18DereTypesAndRpgGames() {
        assertEquals(18, BuiltInData.dereTypes.size)
        assertEquals(5, BuiltInData.dereTypes.count { it.category == com.qing.localai.model.DereCategory.CORE })
        assertEquals(13, BuiltInData.dereTypes.count { it.category == com.qing.localai.model.DereCategory.SPINOFF })
        val games = BuiltInData.characters.map { it.game }.toSet()
        assertTrue(games.contains("Genshin Impact"))
        assertTrue(games.contains("Honkai: Star Rail"))
        assertTrue(games.contains("Zenless Zone Zero"))
        assertTrue(games.contains("Honkai Impact 3rd"))
        assertTrue(games.contains("Silver Palace"))
        assertTrue(games.contains("Neverness to Everness"))
        assertTrue(BuiltInData.characters.any { it.name == "Keqing" })
        assertTrue(BuiltInData.characters.any { it.name == "Charlotte" })
        assertTrue(BuiltInData.characters.any { it.name == "Ganyu" })
    }
}
