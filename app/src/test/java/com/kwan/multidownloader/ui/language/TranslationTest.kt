package com.kwan.multidownloader.ui.language

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Every English string has a Khmer one, with the same placeholders, so nothing shows half translated or crashes on format. */
class TranslationTest {
    private val english = load("values")
    private val khmer = load("values-km")

    @Test fun every_string_is_translated() {
        val missing = english.keys - khmer.keys
        assertTrue("Missing in values-km: $missing", missing.isEmpty())
        val extra = khmer.keys - english.keys
        assertTrue("Not in English (or marked translatable=\"false\"): $extra", extra.isEmpty())
    }

    @Test fun placeholders_match() {
        for ((name, text) in english) {
            val translated = khmer[name] ?: continue
            assertEquals("Placeholders in $name", placeholders(text), placeholders(translated))
        }
    }

    @Test fun every_language_has_a_flag_and_its_own_name() {
        AppLanguage.entries.forEach {
            assertTrue(it.flag.isNotBlank())
            assertTrue(it.nativeName.isNotBlank())
        }
        assertEquals(AppLanguage.ENGLISH, AppLanguage.DEFAULT)
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("fr"))
        assertEquals(AppLanguage.KHMER, AppLanguage.fromTag("km"))
    }

    private fun placeholders(text: String): List<String> =
        Regex("""%(\d+\$)?[sd]""").findAll(text).map { it.value }.sorted().toList()

    /** name → text; plurals by their "other" form, the one Khmer has. Untranslatable strings are left out. */
    private fun load(folder: String): Map<String, String> {
        val file = File("src/main/res/$folder/strings.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val out = mutableMapOf<String, String>()
        val root = doc.documentElement
        for (i in 0 until root.childNodes.length) {
            val node = root.childNodes.item(i) as? Element ?: continue
            if (node.getAttribute("translatable") == "false") continue
            val name = node.getAttribute("name")
            when (node.tagName) {
                "string" -> out[name] = node.textContent
                "plurals" -> {
                    val items = node.getElementsByTagName("item")
                    val other = (0 until items.length).map { items.item(it) as Element }.first { it.getAttribute("quantity") == "other" }
                    out[name] = other.textContent
                }
            }
        }
        return out
    }
}
