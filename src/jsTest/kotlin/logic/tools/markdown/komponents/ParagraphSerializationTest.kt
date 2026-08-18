package logic.tools.markdown.komponents

import kotlinx.browser.document
import logic.tools.markdown.komponents.markdown.components.MarkdownParagraph
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression test for a bug where a text node consisting of nothing but a single space between two
 * inline elements (e.g. bolding two nearby words one at a time leaves a lone space between the
 * resulting `markdown-strong` spans) was dropped entirely by
 * [logic.tools.markdown.komponents.markdown.components.MarkdownParagraph.getMarkdown] instead of
 * being kept as the real inter-word content it is.
 */
class ParagraphSerializationTest {

    @Test
    fun aLoneSpaceBetweenTwoInlineElementsIsPreserved() {
        val paragraph = createElement("markdown-paragraph") {
            appendChild(createElement("markdown-strong") { textContent = "France" })
            appendChild(document.createTextNode(" "))
            appendChild(createElement("markdown-strong") { textContent = "italie" })
            appendChild(document.createTextNode(" et Japon"))
        } as MarkdownParagraph

        assertEquals("**France** **italie** et Japon\n\n", paragraph.getMarkdown())
    }

    /**
     * Regression test for a bug where a double-click word selection that includes the word's
     * trailing space (a real browser behavior, not specific to this editor) got bolded as a whole,
     * and [logic.tools.markdown.komponents.markdown.components.MarkdownStrong.getMarkdown] then
     * `.trim()`ed that space away entirely — required by CommonMark, which forbids whitespace
     * touching the inside of `**` delimiters, but the space needs to move outside the markers, not
     * disappear.
     */
    @Test
    fun trailingSpaceCaughtInsideABoldSelectionMovesOutsideTheMarkers() {
        val paragraph = createElement("markdown-paragraph") {
            appendChild(createElement("markdown-strong") { textContent = "France " }) // trailing space included in the selection
            appendChild(document.createTextNode("italie et Japon"))
        } as MarkdownParagraph

        assertEquals("**France** italie et Japon\n\n", paragraph.getMarkdown())
    }
}
