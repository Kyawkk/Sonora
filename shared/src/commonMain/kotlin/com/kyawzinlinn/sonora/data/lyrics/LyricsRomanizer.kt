package com.kyawzinlinn.sonora.data.lyrics

/**
 * Lightweight, zero-dependency KMP transliterator for Korean Hangul (Revised Romanization) and
 * Japanese Hiragana/Katakana (Hepburn). Used to offer an instant "Romanize" toggle in LyricsView.
 */
object LyricsRomanizer {

    fun hasRomanizableScript(text: String): Boolean = text.any { ch ->
        ch in '\uAC00'..'\uD7A3' || ch in '\u3040'..'\u309F' || ch in '\u30A0'..'\u30FF'
    }

    fun romanize(text: String): String {
        if (text.isBlank()) return text
        val out = StringBuilder(text.length * 2)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                ch in '\uAC00'..'\uD7A3' -> {
                    out.append(romanizeHangulSyllable(ch))
                    // Separate adjacent Hangul syllables gently only if needed; keep word flow natural.
                    if (i + 1 < text.length && text[i + 1] in '\uAC00'..'\uD7A3') {
                        // Revised Romanization writes syllables together within words; insert hyphen
                        // only if previous ended in vowel and next starts with vowel (silent ieung).
                        val nextJamo = (text[i + 1].code - 0xAC00) / (21 * 28)
                        val curFinal = (ch.code - 0xAC00) % 28
                        if (curFinal == 0 && nextJamo == 11) out.append('-')
                    }
                    i++
                }
                ch in '\u3040'..'\u30FF' -> {
                    val norm = toHiragana(ch)
                    // Small tsu (っ/ッ) doubles the next consonant
                    if (norm == 'っ' && i + 1 < text.length) {
                        val nextKana = kanaToRomaji(text, i + 1).first
                        if (nextKana.isNotEmpty() && nextKana[0].isLetter()) {
                            out.append(nextKana[0])
                        }
                        i++
                    } else if (norm == 'ー') {
                        // Long vowel mark: repeat last vowel if present
                        val lastVowel = out.lastOrNull { it in "aeiou" }
                        if (lastVowel != null) out.append(lastVowel)
                        i++
                    } else {
                        val (romaji, consumed) = kanaToRomaji(text, i)
                        out.append(romaji)
                        i += consumed
                    }
                }
                else -> {
                    out.append(ch)
                    i++
                }
            }
        }
        return out.toString()
    }

    private fun romanizeHangulSyllable(ch: Char): String {
        val code = ch.code - 0xAC00
        val initial = code / (21 * 28)
        val medial = (code % (21 * 28)) / 28
        val final = code % 28
        return INITIALS[initial] + MEDIALS[medial] + FINALS[final]
    }

    private fun toHiragana(ch: Char): Char =
        if (ch in '\u30A1'..'\u30F6') (ch.code - 0x60).toChar() else ch

    private fun kanaToRomaji(text: String, index: Int): Pair<String, Int> {
        val c1 = toHiragana(text[index])
        if (index + 1 < text.length) {
            val c2 = toHiragana(text[index + 1])
            val digraph = "$c1$c2"
            KANA_DIGRAPHS[digraph]?.let { return it to 2 }
        }
        return (KANA_MONOS[c1] ?: text[index].toString()) to 1
    }

    private val INITIALS = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s",
        "ss", "", "j", "jj", "ch", "k", "t", "p", "h",
    )

    private val MEDIALS = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa",
        "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i",
    )

    private val FINALS = arrayOf(
        "", "k", "k", "k", "n", "n", "n", "t", "l", "k",
        "m", "l", "l", "l", "p", "l", "m", "p", "p", "t",
        "t", "ng", "t", "t", "k", "t", "p", "t",
    )

    private val KANA_DIGRAPHS = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo",
        "てぃ" to "ti", "でぃ" to "di", "うぃ" to "wi", "うぇ" to "we",
    )

    private val KANA_MONOS = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'を' to "wo", 'ん' to "n",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ゔ' to "vu",
    )
}
