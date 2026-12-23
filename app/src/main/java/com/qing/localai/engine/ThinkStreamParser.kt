package com.qing.localai.engine

/**
 * Stateful streaming parser for Qwen3 / Qing `<think>...</think>` blocks.
 * Guarantees zero raw-tag flicker even when `<think>` or `</think>` splits across tokens.
 */
class ThinkStreamParser {
    private enum class State { START, IN_THINK, IN_ANSWER }

    private var state = State.START
    private val pending = StringBuilder()
    private val thinkingBuf = StringBuilder()
    private val answerBuf = StringBuilder()

    val thinking: String get() = thinkingBuf.toString()
    val answer: String get() = answerBuf.toString()
    val isCurrentlyThinking: Boolean get() = state == State.IN_THINK

    fun feed(chunk: String) {
        if (chunk.isEmpty()) return
        pending.append(chunk)
        process()
    }

    fun finish() {
        if (pending.isNotEmpty()) {
            when (state) {
                State.IN_THINK -> thinkingBuf.append(pending)
                State.START, State.IN_ANSWER -> answerBuf.append(pending)
            }
            pending.clear()
        }
        state = State.IN_ANSWER
    }

    private fun process() {
        while (pending.isNotEmpty()) {
            when (state) {
                State.START -> {
                    val trimmed = pending.toString().trimStart()
                    if (trimmed.isEmpty()) return
                    if (trimmed.startsWith(OPEN_TAG)) {
                        val openIdx = pending.indexOf(OPEN_TAG)
                        pending.delete(0, openIdx + OPEN_TAG.length)
                        stripLeadingNewlines(pending)
                        state = State.IN_THINK
                    } else if (OPEN_TAG.startsWith(trimmed)) {
                        return
                    } else {
                        answerBuf.append(pending)
                        pending.clear()
                        state = State.IN_ANSWER
                    }
                }
                State.IN_THINK -> {
                    val closeIdx = pending.indexOf(CLOSE_TAG)
                    if (closeIdx >= 0) {
                        thinkingBuf.append(pending.substring(0, closeIdx).trimEnd())
                        pending.delete(0, closeIdx + CLOSE_TAG.length)
                        stripLeadingNewlines(pending)
                        state = State.IN_ANSWER
                    } else {
                        val safeLen = safeFlushLength(pending, CLOSE_TAG)
                        if (safeLen > 0) {
                            thinkingBuf.append(pending.substring(0, safeLen))
                            pending.delete(0, safeLen)
                        }
                        return
                    }
                }
                State.IN_ANSWER -> {
                    answerBuf.append(pending)
                    pending.clear()
                }
            }
        }
    }

    private fun stripLeadingNewlines(buf: StringBuilder) {
        while (buf.isNotEmpty() && (buf[0] == '\n' || buf[0] == '\r')) {
            buf.deleteCharAt(0)
        }
    }

    private fun safeFlushLength(buf: CharSequence, tag: String): Int {
        val maxCheck = minOf(buf.length, tag.length - 1)
        for (len in maxCheck downTo 1) {
            if (tag.startsWith(buf.subSequence(buf.length - len, buf.length))) {
                return buf.length - len
            }
        }
        return buf.length
    }

    private companion object {
        const val OPEN_TAG = "<think>"
        const val CLOSE_TAG = "</think>"
    }
}
