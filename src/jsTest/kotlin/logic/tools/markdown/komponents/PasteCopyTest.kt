package logic.tools.markdown.komponents

import logic.tools.markdown.komponents.editor.MarkdownDocument
import logic.tools.markdown.komponents.tsstack.parseMarkdown
import kotlinx.browser.document
import org.w3c.dom.clipboard.ClipboardEvent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression coverage for a bug report: copying a snippet out of this editor (e.g. from inside a
 * code block) and pasting it elsewhere kept the source's raw styling/font forever, because nothing
 * ever put a `text/markdown` entry on the clipboard on copy, so paste always fell back to the
 * browser's native (unnormalized) HTML paste. Fixed by [MarkdownDocument]'s `copy`/`cut` handlers
 * writing `text/markdown` (via `getMarkdownWithTextForElement`), and by giving `paste` a best-effort
 * `text/html` -> markdown fallback (bold/italic/links/images only) for genuinely external sources.
 */
class PasteCopyTest {

    private fun newDataTransfer(): dynamic = js("new DataTransfer()")

    private fun dispatchClipboardEvent(doc: MarkdownDocument, type: String, dataTransfer: dynamic): dynamic {
        val init = js("({})")
        init.clipboardData = dataTransfer
        init.bubbles = true
        init.cancelable = true
        val event = js("new ClipboardEvent(type, init)")
        doc.dispatchEvent(event.unsafeCast<ClipboardEvent>())
        return event
    }

    private fun setUpEditableDocument(markdown: String): MarkdownDocument {
        val doc = createElement("markdown-document") as MarkdownDocument
        doc.parser = ::parseMarkdown
        document.body?.appendChild(doc)
        doc.markdown = markdown
        return doc
    }

    private fun collapseCaretAtEndOf(doc: MarkdownDocument) {
        val paragraph = doc.querySelector("markdown-paragraph") ?: error("expected a paragraph")
        val textNode = paragraph.firstChild ?: error("expected paragraph text")
        val range = document.createRange()
        range.setStart(textNode, textNode.textContent?.length ?: 0)
        range.collapse(true)
        val selection = doc.getSelection()
        selection?.removeAllRanges()
        selection?.addRange(range)
    }

    @Test
    fun pasteFallsBackToPlainTextWhenClipboardHasNoMarkdownOrHtml() {
        val doc = setUpEditableDocument("hello ")
        try {
            collapseCaretAtEndOf(doc)

            val dataTransfer = newDataTransfer()
            dataTransfer.setData("text/plain", "world")
            dispatchClipboardEvent(doc, "paste", dataTransfer)

            assertEquals("hello world\n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }

    @Test
    fun pasteConvertsEssentialHtmlFormattingWhenNoMarkdownMimeIsPresent() {
        val doc = setUpEditableDocument("hello ")
        try {
            collapseCaretAtEndOf(doc)

            val dataTransfer = newDataTransfer()
            dataTransfer.setData("text/plain", "world")
            dataTransfer.setData("text/html", "<span style=\"font-family: Comic Sans MS\"><b>world</b></span>")
            dispatchClipboardEvent(doc, "paste", dataTransfer)

            assertEquals("hello **world**\n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }

    @Test
    fun pasteKeepsLiteralAngleBracketsFromPlainHtmlInsteadOfDroppingThem() {
        val doc = setUpEditableDocument("hello ")
        try {
            collapseCaretAtEndOf(doc)

            val turtlePrefix = "@prefix : <http://www.logic.tools/test/weather/weather#>."
            // A real browser HTML-entity-encodes text before ever putting it on the clipboard
            // (a literal, unescaped `<...>` in text/html is invalid HTML and would be swallowed
            // by the HTML parser before this editor's paste handling even sees it) - build the
            // html payload the same way to match what paste actually receives in practice.
            val span = document.createElement("span")
            span.textContent = turtlePrefix
            val dataTransfer = newDataTransfer()
            dataTransfer.setData("text/plain", turtlePrefix)
            dataTransfer.setData("text/html", span.outerHTML)
            dispatchClipboardEvent(doc, "paste", dataTransfer)

            // htmlToMarkdownFragment builds DOM directly instead of markdown text, so this never
            // reaches any renderer's autolink/tag heuristics in the first place - the text lands
            // as a plain, un-linkified text node, and round-trips exactly.
            assertEquals("hello $turtlePrefix\n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }

    @Test
    fun copyPutsMarkdownOnTheClipboardForTheSelectedRange() {
        val doc = setUpEditableDocument("a **bold** word")
        try {
            val strong = doc.querySelector("markdown-strong") ?: error("expected markdown-strong")
            val range = document.createRange()
            range.selectNode(strong)
            val selection = doc.getSelection()
            selection?.removeAllRanges()
            selection?.addRange(range)

            val dataTransfer = newDataTransfer()
            dispatchClipboardEvent(doc, "copy", dataTransfer)

            assertEquals("**bold**", dataTransfer.getData("text/markdown"))
            assertEquals("bold", dataTransfer.getData("text/plain"))
        } finally {
            document.body?.removeChild(doc)
        }
    }
}
