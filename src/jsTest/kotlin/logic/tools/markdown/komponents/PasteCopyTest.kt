package logic.tools.markdown.komponents

import logic.tools.markdown.komponents.editor.MarkdownDocument
import logic.tools.markdown.komponents.tsstack.parseMarkdown
import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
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

    /**
     * Regression coverage: an earlier version of the foreign-target guard checked `event.target`
     * instead of focus, on the assumption that a native paste always targets the contenteditable
     * host (`this`). It doesn't - real Chrome can target a more specific descendant node under the
     * caret - so that check misfired and rejected ordinary in-document pastes. Unlike the other
     * tests here, this one dispatches on that descendant (not on `doc` itself) to reproduce that.
     */
    @Test
    fun pasteStillWorksWhenTheEventTargetsADescendantRatherThanTheDocumentItself() {
        val doc = setUpEditableDocument("hello ")
        try {
            collapseCaretAtEndOf(doc)
            doc.unsafeCast<HTMLElement>().focus()
            val paragraph = doc.querySelector("markdown-paragraph") ?: error("expected a paragraph")

            val dataTransfer = newDataTransfer()
            dataTransfer.setData("text/plain", "world")
            dataTransfer.setData("text/html", "<span style=\"font-family: Comic Sans MS\"><b>world</b></span>")
            val init = js("({})")
            init.clipboardData = dataTransfer
            init.bubbles = true
            init.cancelable = true
            init.composed = true
            val event = js("new ClipboardEvent('paste', init)")
            paragraph.dispatchEvent(event.unsafeCast<ClipboardEvent>())

            assertEquals("hello **world**\n\n", doc.getMarkdown())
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

    /**
     * Regression coverage for a bug report: a host app embeds a custom element (e.g. a code-block
     * editor) as a child of the document, with a real `<input>` behind a *closed* shadow root
     * somewhere inside it. Pasting into that input got hijacked by the document's own `paste`
     * handler - `document.activeElement`/`shadowRoot` drilling can't see past a closed shadow
     * boundary, so it bottomed out at the foreign custom element itself and wasn't recognized as
     * foreign. Fixed by also checking `event.target`, which the browser itself retargets to that
     * same foreign custom element regardless of what's closed inside it.
     */
    @Test
    fun pasteInsideForeignClosedShadowInputIsNotHijacked() {
        val doc = setUpEditableDocument("hello ")
        try {
            js(
                """
                if (!customElements.get('fake-code-editor-with-closed-shadow-input')) {
                    customElements.define('fake-code-editor-with-closed-shadow-input', class extends HTMLElement {
                        constructor() {
                            super();
                            const shadow = this.attachShadow({ mode: 'closed' });
                            this._input = document.createElement('input');
                            shadow.appendChild(this._input);
                        }
                    });
                }
                """
            )
            // set the document's own Selection *before* moving focus into the input - setting a
            // Selection range inside a contenteditable region shifts focus to it as a side effect,
            // which would undo the input's focus if done afterwards. In the real bug this ordering
            // is exactly what happens: the document had focus and a real caret from earlier
            // editing, then the user *clicked* into the input (a plain focus change, untouched by
            // any Selection API call) - so the stale range and the input's focus coexist.
            collapseCaretAtEndOf(doc)

            val codeEditor = createElement("fake-code-editor-with-closed-shadow-input")
            doc.appendChild(codeEditor)
            val input = codeEditor.asDynamic()._input.unsafeCast<HTMLInputElement>()
            input.focus()

            val dataTransfer = newDataTransfer()
            dataTransfer.setData("text/plain", "should stay in the input")
            val init = js("({})")
            init.clipboardData = dataTransfer
            init.bubbles = true
            init.cancelable = true
            init.composed = true
            val event = js("new ClipboardEvent('paste', init)")
            input.dispatchEvent(event.unsafeCast<ClipboardEvent>())

            assertEquals("hello \n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }
}
