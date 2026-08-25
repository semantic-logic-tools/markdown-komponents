package logic.tools.markdown.komponents

import logic.tools.markdown.komponents.editor.MarkdownDocument
import logic.tools.markdown.komponents.markdown.components.MarkdownImage
import kotlinx.browser.document
import org.w3c.dom.Node
import org.w3c.dom.events.KeyboardEvent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression coverage for a bug report: deleting an image was "compliqué" (fiddly/inconsistent).
 * Two real gaps in [MarkdownDocument]'s Backspace/Delete handling:
 *  - `handleDeleteKeyDown` had no equivalent of Backspace's "next sibling is a whole deletable
 *    component" branch, so pressing Delete right before an image never removed it at all.
 *  - both handlers only recognized that sibling via a `Text`-node anchor (`previousSibling`/
 *    `nextSibling`); when the image has no adjacent text node to host a caret (e.g. it's the last
 *    child of its paragraph), the Selection API anchors on the paragraph element itself with an
 *    offset that's a child index instead - which the old sibling lookup never accounted for.
 */
class ImageDeletionTest {

    private fun setUpEditableDocument(): MarkdownDocument {
        val doc = createElement("markdown-document") as MarkdownDocument
        document.body?.appendChild(doc)
        return doc
    }

    private fun setCaret(doc: MarkdownDocument, node: Node, offset: Int) {
        val range = document.createRange()
        range.setStart(node, offset)
        range.collapse(true)
        val selection = doc.getSelection()
        selection?.removeAllRanges()
        selection?.addRange(range)
        // `currentSelection`/`editable` are only refreshed by the (normally async) native
        // "selectionchange" event - dispatch one synchronously so the keydown handler below sees
        // the selection we just set, matching the steady state a real user's caret settles into.
        document.dispatchEvent(js("new Event('selectionchange')"))
    }

    private fun dispatchKeyDown(doc: MarkdownDocument, code: String) {
        val init = js("({})")
        init.code = code
        init.bubbles = true
        init.cancelable = true
        val event = js("new KeyboardEvent('keydown', init)")
        doc.dispatchEvent(event.unsafeCast<KeyboardEvent>())
    }

    private fun newImage(): MarkdownImage =
        (document.createElement("markdown-image") as MarkdownImage).apply { destination = "https://example.com/x.png" }

    @Test
    fun hoverDeleteButtonRemovesTheImage() {
        val doc = setUpEditableDocument()
        try {
            val paragraph = document.createElement("markdown-paragraph")
            val before = document.createTextNode("hello ")
            val image = newImage()
            val after = document.createTextNode(" world")
            paragraph.appendChild(before)
            paragraph.appendChild(image)
            paragraph.appendChild(after)
            doc.appendChild(paragraph)

            val deleteButton = image.shadowRoot?.querySelector(".delete") ?: error("expected a delete button in the image's shadow DOM")
            deleteButton.dispatchEvent(js("new MouseEvent('click', { bubbles: true })").unsafeCast<org.w3c.dom.events.Event>())

            assertEquals("hello  world\n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }

    @Test
    fun deleteKeyRemovesAnImageRightAfterTheCaret() {
        val doc = setUpEditableDocument()
        try {
            val paragraph = document.createElement("markdown-paragraph")
            val before = document.createTextNode("hello ")
            val after = document.createTextNode(" world")
            paragraph.appendChild(before)
            paragraph.appendChild(newImage())
            paragraph.appendChild(after)
            doc.appendChild(paragraph)

            setCaret(doc, before, before.length)
            dispatchKeyDown(doc, "Delete")

            assertEquals("hello  world\n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }

    @Test
    fun backspaceRemovesAnImageRightBeforeTheCaret() {
        val doc = setUpEditableDocument()
        try {
            val paragraph = document.createElement("markdown-paragraph")
            val before = document.createTextNode("hello ")
            val after = document.createTextNode(" world")
            paragraph.appendChild(before)
            paragraph.appendChild(newImage())
            paragraph.appendChild(after)
            doc.appendChild(paragraph)

            setCaret(doc, after, 0)
            dispatchKeyDown(doc, "Backspace")

            assertEquals("hello  world\n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }

    @Test
    fun backspaceRemovesAnImageThatIsTheLastChildOfItsParagraphWithNoTrailingTextNode() {
        val doc = setUpEditableDocument()
        try {
            val paragraph = document.createElement("markdown-paragraph")
            val before = document.createTextNode("hello ")
            paragraph.appendChild(before)
            paragraph.appendChild(newImage()) // last child - no trailing text node to host a caret

            doc.appendChild(paragraph)

            // caret "after" the image lands on the paragraph itself (offset = child count), not on
            // any text node - exactly the shape the old previousSibling-of-a-Text-node check missed.
            setCaret(doc, paragraph, paragraph.childNodes.length)
            dispatchKeyDown(doc, "Backspace")

            assertEquals("hello \n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }

    @Test
    fun deleteKeyRemovesAnImageThatIsTheFirstChildOfItsParagraphWithNoLeadingTextNode() {
        val doc = setUpEditableDocument()
        try {
            val paragraph = document.createElement("markdown-paragraph")
            val after = document.createTextNode(" world")
            paragraph.appendChild(newImage()) // first child - no leading text node to host a caret
            paragraph.appendChild(after)
            doc.appendChild(paragraph)

            // caret "before" the image lands on the paragraph itself at offset 0.
            setCaret(doc, paragraph, 0)
            dispatchKeyDown(doc, "Delete")

            assertEquals(" world\n\n", doc.getMarkdown())
        } finally {
            document.body?.removeChild(doc)
        }
    }
}
