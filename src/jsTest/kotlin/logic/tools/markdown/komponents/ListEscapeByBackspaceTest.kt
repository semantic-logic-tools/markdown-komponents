package logic.tools.markdown.komponents

import logic.tools.markdown.komponents.editor.MarkdownDocument
import logic.tools.markdown.komponents.markdown.components.MarkdownList
import logic.tools.markdown.komponents.markdown.components.MarkdownNumericList
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression test for a bug report: unlike Word/Outlook/Teams, this editor had no way to leave a
 * list once you were in it short of clicking outside — Backspace at the start of a list item
 * always merged into the previous bullet (never dropped the bullet formatting), and Enter on an
 * already-empty bullet just kept adding more empty bullets instead of exiting the list. Both are
 * wired through [MarkdownList.escapeByBackspace]/[MarkdownNumericList.escapeByBackspace], tested
 * here directly (the keyboard-event plumbing that calls them lives in MarkdownDocument).
 */
class ListEscapeByBackspaceTest {

    @Test
    fun soleItemEscapingLeavesJustAPlainParagraph() {
        val doc = createElement("markdown-document") as MarkdownDocument
        val list = createElement("markdown-list") as MarkdownList
        val item = createElement("markdown-list-item") { textContent = "hello" }
        list.appendChild(item)
        doc.appendChild(list)

        list.escapeByBackspace(item)

        assertEquals("hello\n\n", doc.getMarkdown())
    }

    @Test
    fun lastItemEscapingLeavesPrecedingItemsAsAList() {
        val doc = createElement("markdown-document") as MarkdownDocument
        val list = createElement("markdown-list") as MarkdownList
        val first = createElement("markdown-list-item") { textContent = "one" }
        val last = createElement("markdown-list-item") { textContent = "two" }
        list.appendChild(first)
        list.appendChild(last)
        doc.appendChild(list)

        list.escapeByBackspace(last)

        assertEquals("  - one\n\ntwo\n\n", doc.getMarkdown())
    }

    @Test
    fun firstItemEscapingLeavesFollowingItemsAsASeparateList() {
        val doc = createElement("markdown-document") as MarkdownDocument
        val list = createElement("markdown-list") as MarkdownList
        val first = createElement("markdown-list-item") { textContent = "one" }
        val last = createElement("markdown-list-item") { textContent = "two" }
        list.appendChild(first)
        list.appendChild(last)
        doc.appendChild(list)

        list.escapeByBackspace(first)

        assertEquals("one\n\n  - two\n\n", doc.getMarkdown())
    }

    @Test
    fun middleItemEscapingSplitsTheListInTwo() {
        val doc = createElement("markdown-document") as MarkdownDocument
        val list = createElement("markdown-list") as MarkdownList
        val first = createElement("markdown-list-item") { textContent = "one" }
        val middle = createElement("markdown-list-item") { textContent = "two" }
        val last = createElement("markdown-list-item") { textContent = "three" }
        list.appendChild(first)
        list.appendChild(middle)
        list.appendChild(last)
        doc.appendChild(list)

        list.escapeByBackspace(middle)

        assertEquals("  - one\n\ntwo\n\n  - three\n\n", doc.getMarkdown())
    }

    @Test
    fun numericListMiddleItemEscapingContinuesNumberingAfterTheSplit() {
        val doc = createElement("markdown-document") as MarkdownDocument
        val list = createElement("markdown-numeric-list") as MarkdownNumericList
        val first = createElement("markdown-numeric-list-item") { textContent = "one" }
        val middle = createElement("markdown-numeric-list-item") { textContent = "two" }
        val last = createElement("markdown-numeric-list-item") { textContent = "three" }
        list.appendChild(first)
        list.appendChild(middle)
        list.appendChild(last)
        doc.appendChild(list)

        list.escapeByBackspace(middle)

        val nextList = doc.lastElementChild as MarkdownNumericList
        assertEquals(3, nextList.start)
    }
}
