package com.yjorimhdok.pephan.lib

/**
 * Pure Kotlin port of lz-string compressToEncodedURIComponent / decompressFromEncodedURIComponent
 * để mã QR PEPHAN1: và PEPHAN-SYNC1: tương thích 100% byte-for-byte với bản web.
 */
object LzString {
    private const val KEY_STR_URI_SAFE =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-\$ "
    private val keyStr = KEY_STR_URI_SAFE.trimEnd()
    private val baseReverseDic: Map<Char, Int> by lazy {
        keyStr.withIndex().associate { (i, c) -> c to i }
    }

    fun compressToEncodedURIComponent(input: String?): String {
        if (input == null) return ""
        return _compress(input, 6) { a -> keyStr[a] }
    }

    fun decompressFromEncodedURIComponent(input: String?): String? {
        if (input == null) return ""
        if (input.isEmpty()) return null
        val normalized = input.replace(' ', '+')
        return _decompress(normalized.length, 32) { idx ->
            baseReverseDic[normalized[idx]] ?: 0
        }
    }

    private fun _compress(uncompressed: String, bitsPerChar: Int, getCharFromInt: (Int) -> Char): String {
        if (uncompressed.isEmpty()) return ""
        val contextDictionary = HashMap<String, Int>()
        val contextDictionaryToCreate = HashSet<String>()
        var contextC: String
        var contextWC: String
        var contextW = ""
        var contextEnlargeIn = 2
        var contextDictSize = 3
        var contextNumBits = 2
        val contextData = StringBuilder()
        var contextDataVal = 0
        var contextDataPosition = 0

        fun pushBit(bit: Int) {
            contextDataVal = (contextDataVal shl 1) or (bit and 1)
            if (contextDataPosition == bitsPerChar - 1) {
                contextDataPosition = 0
                contextData.append(getCharFromInt(contextDataVal))
                contextDataVal = 0
            } else {
                contextDataPosition++
            }
        }

        fun decrementEnlargeIn() {
            contextEnlargeIn--
            if (contextEnlargeIn == 0) {
                contextEnlargeIn = 1 shl contextNumBits
                contextNumBits++
            }
        }

        fun flushW() {
            if (contextW in contextDictionaryToCreate) {
                val firstCode = contextW[0].code
                if (firstCode < 256) {
                    repeat(contextNumBits) { pushBit(0) }
                    var value = firstCode
                    repeat(8) {
                        pushBit(value and 1)
                        value = value shr 1
                    }
                } else {
                    var value = 1
                    repeat(contextNumBits) {
                        pushBit(value)
                        value = 0
                    }
                    value = firstCode
                    repeat(16) {
                        pushBit(value and 1)
                        value = value shr 1
                    }
                }
                decrementEnlargeIn()
                contextDictionaryToCreate.remove(contextW)
            } else {
                var value = contextDictionary[contextW] ?: 0
                repeat(contextNumBits) {
                    pushBit(value and 1)
                    value = value shr 1
                }
            }
            decrementEnlargeIn()
        }

        for (ii in uncompressed.indices) {
            contextC = uncompressed[ii].toString()
            if (contextC !in contextDictionary) {
                contextDictionary[contextC] = contextDictSize++
                contextDictionaryToCreate.add(contextC)
            }
            contextWC = contextW + contextC
            if (contextWC in contextDictionary) {
                contextW = contextWC
            } else {
                flushW()
                contextDictionary[contextWC] = contextDictSize++
                contextW = contextC
            }
        }

        if (contextW.isNotEmpty()) {
            flushW()
        }

        // End of stream marker (2)
        var value = 2
        repeat(contextNumBits) {
            pushBit(value and 1)
            value = value shr 1
        }

        // Flush remaining bits
        while (true) {
            contextDataVal = contextDataVal shl 1
            if (contextDataPosition == bitsPerChar - 1) {
                contextData.append(getCharFromInt(contextDataVal))
                break
            } else {
                contextDataPosition++
            }
        }
        return contextData.toString()
    }

    private fun _decompress(length: Int, resetValue: Int, getNextValue: (Int) -> Int): String? {
        val dictionary = ArrayList<String>()
        var enlargeIn = 4
        var dictSize = 4
        var numBits = 3
        val result = StringBuilder()
        var w: String
        var entry: String
        var c = ""

        var dataVal = getNextValue(0)
        var dataPosition = resetValue
        var dataIndex = 1

        fun readBits(count: Int): Int {
            var bits = 0
            var maxpower = 1 shl count
            var power = 1
            while (power != maxpower) {
                val resb = dataVal and dataPosition
                dataPosition = dataPosition shr 1
                if (dataPosition == 0) {
                    dataPosition = resetValue
                    dataVal = if (dataIndex < length) getNextValue(dataIndex++) else 0
                }
                bits = bits or ((if (resb > 0) 1 else 0) * power)
                power = power shl 1
            }
            return bits
        }

        repeat(3) { i -> dictionary.add(i.toChar().toString()) }

        when (readBits(2)) {
            0 -> c = readBits(8).toChar().toString()
            1 -> c = readBits(16).toChar().toString()
            2 -> return ""
        }
        dictionary.add(c)
        w = c
        result.append(c)

        while (true) {
            if (dataIndex > length) return ""
            var code = readBits(numBits)
            when (code) {
                0 -> {
                    if (dictSize >= dictionary.size) dictionary.add(readBits(8).toChar().toString())
                    else dictionary[dictSize] = readBits(8).toChar().toString()
                    code = dictSize++
                    enlargeIn--
                }
                1 -> {
                    if (dictSize >= dictionary.size) dictionary.add(readBits(16).toChar().toString())
                    else dictionary[dictSize] = readBits(16).toChar().toString()
                    code = dictSize++
                    enlargeIn--
                }
                2 -> return result.toString()
            }

            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }

            entry = if (code < dictionary.size) {
                dictionary[code]
            } else if (code == dictSize) {
                w + w[0]
            } else {
                return null
            }
            result.append(entry)
            dictionary.add(w + entry[0])
            dictSize++
            enlargeIn--
            w = entry

            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }
        }
    }
}
