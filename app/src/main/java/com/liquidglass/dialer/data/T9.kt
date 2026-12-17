package com.liquidglass.dialer.data

object Alphabet {
    val cyrillic: List<Char> = "АБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЭЮЯ".toList()
    val latin: List<Char> = ('A'..'Z').toList()
    val all: List<Char> = cyrillic + latin + '#'

    private val fold: Map<Char, Char> = mapOf(
        'Ё' to 'Е', 'Ә' to 'А', 'Ғ' to 'Г', 'Қ' to 'К', 'Ң' to 'Н',
        'Ө' to 'О', 'Ү' to 'У', 'Ұ' to 'У', 'Һ' to 'Х', 'І' to 'И'
    )

    fun letterOf(name: String): Char {
        val c = name.trim().firstOrNull { it.isLetterOrDigit() } ?: return '#'
        val u = c.uppercaseChar()
        val m = fold[u] ?: u
        return if (m != '#' && m in all) m else '#'
    }

    fun rank(name: String): Int = all.indexOf(letterOf(name))
}

object T9 {
    private val table: Map<Char, Char> = buildMap {
        fun add(d: Char, letters: String) {
            for (ch in letters) put(ch, d)
        }
        add('2', "abcабвгәғ")
        add('3', "defдеёжз")
        add('4', "ghiийкқлі")
        add('5', "jklмнопңө")
        add('6', "mnoрстуүұ")
        add('7', "pqrsфхцчһ")
        add('8', "tuvшщъы")
        add('9', "wxyzьэюя")
    }

    /** Преобразует имя в последовательность цифр T9 (буквы -> цифры, цифры остаются). */
    fun encode(s: String): String = buildString {
        for (ch in s.lowercase()) {
            val d = table[ch]
            if (d != null) append(d) else if (ch.isDigit()) append(ch)
        }
    }

    fun digitsOnly(s: String): String = s.filter { it.isDigit() }

    /** Совпадение для набранных цифр в номеронабирателе. */
    fun matchesDigits(name: String, numbers: List<String>, digits: String): Boolean {
        if (digits.isEmpty()) return false
        return encode(name).contains(digits) || numbers.any { digitsOnly(it).contains(digits) }
    }

    /** Совпадение для текстового поиска (имя / номер / T9 для цифрового запроса). */
    fun matchesQuery(name: String, numbers: List<String>, q: String): Boolean {
        if (q.isBlank()) return true
        if (name.contains(q, ignoreCase = true)) return true
        if (numbers.any { it.contains(q) }) return true
        return q.all { it.isDigit() } && encode(name).contains(q)
    }
}
