package com.nassian.cloudrelay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

/** docs/PRIVACY.md is the source; run store/render-privacy.py when this fails. */
class PrivacyPolicySyncTest {
    private val root = generateSequence(
        seed = File("").absoluteFile,
    ) { it.parentFile }.first { File(it, "docs/PRIVACY.md").exists() }

    private val source = words(
        text = read(
            path = "docs/PRIVACY.md",
        ).replace(
            regex = Regex(
                pattern = """\[([^\]]+)]\([^)]+\)""",
            ),
            replacement = "$1",
        ),
    )

    @Test fun inAppPolicyMatchesSource() {
        val resource = read(
            path = "app/src/main/res/values/privacy.xml",
        )
        val string = Regex(
            pattern = """<string name="privacy_policy">(.*)</string>""",
        ).find(
            input = resource,
        )!!.groupValues[1]
        assertFalse(
            "privacy.xml has hard-wrapped lines. $FIX",
            string.replace(
                oldValue = "\\n\\n",
                newValue = "",
            ).replace(
                oldValue = "\\n•",
                newValue = "",
            ).contains(
                other = "\\n",
            ),
        )
        assertEquals(
            "privacy.xml is out of date. $FIX",
            source.drop(
                n = TITLE_WORDS,
            ),
            words(
                text = string.replace(
                    oldValue = "\\n",
                    newValue = " ",
                ),
            ),
        )
    }

    @Test fun websitePolicyMatchesSource() {
        val page = read(
            path = "store/site/privacy.html",
        )
        val main = Regex(
            pattern = """<main class="policy">(.*)</main>""",
            option = RegexOption.DOT_MATCHES_ALL,
        ).find(
            input = page,
        )!!.groupValues[1].replace(
            oldValue = "YOUR PRIVACY",
            newValue = "",
        )
        assertEquals(
            "store/site/privacy.html is out of date. $FIX, then publish it to the cloud-relay-site repository",
            source,
            words(
                text = main.replace(
                    regex = Regex(
                        pattern = "<[^>]+>",
                    ),
                    replacement = " ",
                ),
            ),
        )
    }

    private fun read(
        path: String,
    ) = File(root, path).readText()

    private fun words(
        text: String,
    ) = text.replace(
        oldValue = "&#x27;",
        newValue = "'",
    ).replace(
        oldValue = "\\'",
        newValue = "'",
    ).split(
        regex = Regex(
            pattern = """[^\p{L}\p{N}'@/-]+""",
        ),
    ).filter { word -> word.any { it.isLetterOrDigit() } }

    private companion object {
        const val TITLE_WORDS = 4
        const val FIX = "Run python3 store/render-privacy.py from the repository root"
    }
}
