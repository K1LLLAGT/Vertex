package com.vertex.terminal.feature.packagemanager.internal.parser

/**
 * Parser for the Debian Packages control file format.
 *
 * The format consists of stanzas separated by blank lines. Each stanza contains
 * one or more "Key: Value" fields. Multi-line values are indicated by continuation
 * lines starting with a space or tab character.
 */
internal class PackagesControlParser {

    /**
     * Parses a Debian Packages control file into a list of raw stanzas.
     *
     * Each stanza is represented as a [Map] from field name to field value.
     * Multi-line field values (e.g. Description) are joined with newlines.
     *
     * @param input the full text content of a Packages control file
     * @return list of stanzas; empty if [input] is blank
     */
    internal fun parse(input: String): List<RawStanza> {
        if (input.isBlank()) return emptyList()

        val stanzas = mutableListOf<RawStanza>()
        val currentFields = mutableMapOf<String, StringBuilder>()
        var currentKey: String? = null

        fun flushStanza() {
            if (currentFields.isNotEmpty()) {
                stanzas.add(currentFields.mapValues { it.value.toString() })
                currentFields.clear()
                currentKey = null
            }
        }

        for (line in input.lineSequence()) {
            when {
                line.isBlank() -> flushStanza()

                line.startsWith(' ') || line.startsWith('\t') -> {
                    // Continuation line — append to current field
                    val key = currentKey
                    if (key != null) {
                        currentFields[key]?.append('\n')?.append(line.trimStart())
                    }
                }

                else -> {
                    val colonIdx = line.indexOf(':')
                    if (colonIdx > 0) {
                        val key = line.substring(0, colonIdx).trim()
                        val value = line.substring(colonIdx + 1).trim()
                        currentKey = key
                        currentFields[key] = StringBuilder(value)
                    }
                }
            }
        }

        flushStanza()

        return stanzas
    }
}

/** A single Debian control stanza: map of field name to raw field value. */
internal typealias RawStanza = Map<String, String>
