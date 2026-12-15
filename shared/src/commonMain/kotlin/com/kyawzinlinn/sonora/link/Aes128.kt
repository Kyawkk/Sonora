package com.kyawzinlinn.sonora.link

/** One-block AES-128 (the same cipher as Android's AES/ECB/NoPadding), written out so it runs on every platform. */
internal object Aes128 {
    private val sbox = IntArray(256)
    private val inverseSbox = IntArray(256)

    init {
        var p = 1
        var q = 1
        do {
            p = (p xor ((p shl 1) and 0xFF) xor (if (p and 0x80 != 0) 0x1B else 0)) and 0xFF
            q = q xor ((q shl 1) and 0xFF)
            q = q xor ((q shl 2) and 0xFF)
            q = q xor ((q shl 4) and 0xFF)
            q = q and 0xFF
            if (q and 0x80 != 0) q = q xor 0x09
            val x = q xor rotl8(q, 1) xor rotl8(q, 2) xor rotl8(q, 3) xor rotl8(q, 4)
            sbox[p] = (x xor 0x63) and 0xFF
        } while (p != 1)
        sbox[0] = 0x63
        for (i in 0 until 256) inverseSbox[sbox[i]] = i
    }

    private fun rotl8(x: Int, s: Int) = ((x shl s) or (x ushr (8 - s))) and 0xFF

    private fun xtime(a: Int) = ((a shl 1) xor (if (a and 0x80 != 0) 0x1B else 0)) and 0xFF

    private fun mul(a: Int, b: Int): Int {
        var x = a
        var y = b
        var r = 0
        while (y != 0) {
            if (y and 1 != 0) r = r xor x
            x = xtime(x)
            y = y ushr 1
        }
        return r
    }

    private fun expandKey(key: ByteArray): IntArray {
        require(key.size == 16)
        val w = IntArray(176)
        for (i in 0 until 16) w[i] = key[i].toInt() and 0xFF
        var rcon = 1
        var i = 16
        while (i < 176) {
            var t0 = w[i - 4]
            var t1 = w[i - 3]
            var t2 = w[i - 2]
            var t3 = w[i - 1]
            if (i % 16 == 0) {
                val n0 = sbox[t1] xor rcon
                val n1 = sbox[t2]
                val n2 = sbox[t3]
                val n3 = sbox[t0]
                t0 = n0; t1 = n1; t2 = n2; t3 = n3
                rcon = xtime(rcon)
            }
            w[i] = w[i - 16] xor t0
            w[i + 1] = w[i - 15] xor t1
            w[i + 2] = w[i - 14] xor t2
            w[i + 3] = w[i - 13] xor t3
            i += 4
        }
        return w
    }

    private fun addRoundKey(s: IntArray, w: IntArray, round: Int) {
        for (i in 0 until 16) s[i] = s[i] xor w[round * 16 + i]
    }

    fun encrypt(key: ByteArray, block: ByteArray): ByteArray {
        require(block.size == 16)
        val w = expandKey(key)
        var s = IntArray(16) { block[it].toInt() and 0xFF }
        addRoundKey(s, w, 0)
        for (round in 1..10) {
            for (i in 0 until 16) s[i] = sbox[s[i]]
            val shifted = IntArray(16) { s[(it + 4 * (it % 4)) % 16] }
            s = shifted
            if (round < 10) {
                val o = IntArray(16)
                for (c in 0 until 4) {
                    val a0 = s[4 * c]; val a1 = s[4 * c + 1]; val a2 = s[4 * c + 2]; val a3 = s[4 * c + 3]
                    o[4 * c] = xtime(a0) xor (xtime(a1) xor a1) xor a2 xor a3
                    o[4 * c + 1] = a0 xor xtime(a1) xor (xtime(a2) xor a2) xor a3
                    o[4 * c + 2] = a0 xor a1 xor xtime(a2) xor (xtime(a3) xor a3)
                    o[4 * c + 3] = (xtime(a0) xor a0) xor a1 xor a2 xor xtime(a3)
                }
                s = o
            }
            addRoundKey(s, w, round)
        }
        return ByteArray(16) { s[it].toByte() }
    }

    fun decrypt(key: ByteArray, block: ByteArray): ByteArray {
        require(block.size == 16)
        val w = expandKey(key)
        var s = IntArray(16) { block[it].toInt() and 0xFF }
        addRoundKey(s, w, 10)
        for (round in 9 downTo 0) {
            val shifted = IntArray(16) { s[(it - 4 * (it % 4) + 16) % 16] }
            s = shifted
            for (i in 0 until 16) s[i] = inverseSbox[s[i]]
            addRoundKey(s, w, round)
            if (round > 0) {
                val o = IntArray(16)
                for (c in 0 until 4) {
                    val a0 = s[4 * c]; val a1 = s[4 * c + 1]; val a2 = s[4 * c + 2]; val a3 = s[4 * c + 3]
                    o[4 * c] = mul(a0, 14) xor mul(a1, 11) xor mul(a2, 13) xor mul(a3, 9)
                    o[4 * c + 1] = mul(a0, 9) xor mul(a1, 14) xor mul(a2, 11) xor mul(a3, 13)
                    o[4 * c + 2] = mul(a0, 13) xor mul(a1, 9) xor mul(a2, 14) xor mul(a3, 11)
                    o[4 * c + 3] = mul(a0, 11) xor mul(a1, 13) xor mul(a2, 9) xor mul(a3, 14)
                }
                s = o
            }
        }
        return ByteArray(16) { s[it].toByte() }
    }
}
