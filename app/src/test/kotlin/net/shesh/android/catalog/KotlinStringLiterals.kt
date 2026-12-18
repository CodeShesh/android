package net.shesh.android.catalog

data class StringLiteral(val line: Int, val text: String)

class KotlinStringLiterals(private val source: String) {
    private var position = 0
    private var line = 1
    private val literals = mutableListOf<StringLiteral>()

    fun scan(): List<StringLiteral> {
        readCode(untilClosingBrace = false)
        return literals
    }

    private fun readCode(untilClosingBrace: Boolean) {
        var depth = 0
        while (position < source.length) {
            when {
                source.startsWith(LINE_COMMENT, position) -> skipTo(source.indexOf('\n', position).takeIf { it >= 0 } ?: source.length)
                source.startsWith(BLOCK_COMMENT_START, position) -> skipTo(
                    source.indexOf(BLOCK_COMMENT_END, position + 2).takeIf { it >= 0 }?.plus(2) ?: source.length,
                )
                source.startsWith(RAW_QUOTES, position) -> {
                    position += RAW_QUOTES.length
                    readString(raw = true)
                }
                current == '"' -> {
                    position++
                    readString(raw = false)
                }
                current == '\'' -> skipCharLiteral()
                current == '{' -> {
                    depth++
                    position++
                }
                current == '}' -> {
                    position++
                    if (depth == 0 && untilClosingBrace) return
                    depth--
                }
                else -> advance()
            }
        }
    }

    private fun readString(raw: Boolean) {
        val startLine = line
        val text = StringBuilder()
        while (position < source.length) {
            when {
                raw && source.startsWith(RAW_QUOTES, position) -> {
                    while (source.startsWith(RAW_QUOTES + "\"", position)) {
                        text.append('"')
                        position++
                    }
                    position += RAW_QUOTES.length
                    break
                }
                !raw && current == '"' -> {
                    position++
                    break
                }
                !raw && current == '\\' -> text.append(readEscape())
                current == '$' && next == '{' -> {
                    position += 2
                    readCode(untilClosingBrace = true)
                }
                current == '$' && next.isIdentifierStart() -> {
                    position++
                    while (position < source.length && (current.isLetterOrDigit() || current == '_')) position++
                }
                else -> {
                    text.append(current)
                    advance()
                }
            }
        }
        literals += StringLiteral(startLine, text.toString())
    }

    private fun readEscape(): Char {
        val marker = source[position + 1]
        position += 2
        return when (marker) {
            'n' -> '\n'
            't' -> '\t'
            'r' -> '\r'
            'b' -> '\b'
            'u' -> source.substring(position, position + 4).toInt(16).toChar().also { position += 4 }
            else -> marker
        }
    }

    private fun skipCharLiteral() {
        position++
        while (position < source.length && current != '\'') position += if (current == '\\') 2 else 1
        position++
    }

    private fun skipTo(end: Int) {
        while (position < end) advance()
    }

    private fun advance() {
        if (current == '\n') line++
        position++
    }

    private val current: Char get() = source[position]

    private val next: Char get() = if (position + 1 < source.length) source[position + 1] else ' '

    private fun Char.isIdentifierStart(): Boolean = isLetter() || this == '_'

    private companion object {
        const val LINE_COMMENT = "//"
        const val BLOCK_COMMENT_START = "/*"
        const val BLOCK_COMMENT_END = "*/"
        const val RAW_QUOTES = "\"\"\""
    }
}
