package logic.tools.markdown.komponents

import logic.tools.markdown.komponents.editor.MarkdownDocument
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression test for a bug where a list item whose content ends in an inline element (e.g. bold)
 * got no line break before whatever followed it — a plain-text-only child got its own trailing
 * "\n" from [logic.tools.markdown.komponents.markdown.ListItem.getMarkdownWithTextForElement], but
 * an inline [logic.tools.markdown.komponents.markdown.MarkdownElement] child (bold, a nested list,
 * ...) did not, so the next sibling or nested sub-list ran onto the same line.
 */
class ListSerializationTest {

    @Test
    fun boldOnlyItemFollowedByASiblingStaysOnItsOwnLine() {
        val doc = createElement("markdown-document") as MarkdownDocument
        doc.appendChild(
            createElement("markdown-list") {
                appendChild(createElement("markdown-list-item") { textContent = "fdsfds" })
                appendChild(
                    createElement("markdown-list-item") {
                        appendChild(createElement("markdown-strong") { textContent = "dfsd" })
                    }
                )
            }
        )

        assertEquals("  - fdsfds\n  - **dfsd**\n\n", doc.getMarkdown())
    }

    @Test
    fun boldOnlyItemFollowedByANestedSubListStaysOnItsOwnLine() {
        val doc = createElement("markdown-document") as MarkdownDocument
        doc.appendChild(
            createElement("markdown-list") {
                appendChild(createElement("markdown-list-item") { textContent = "fdsfds" })
                appendChild(
                    createElement("markdown-list-item") {
                        appendChild(createElement("markdown-strong") { textContent = "dfsd" })
                        appendChild(
                            createElement("markdown-list") {
                                appendChild(createElement("markdown-list-item") { textContent = "fsdfdsf" })
                            }
                        )
                    }
                )
            }
        )

        assertEquals("  - fdsfds\n  - **dfsd**\n    - fsdfdsf\n\n", doc.getMarkdown())
    }

    /**
     * Regression test for a bug where each level of list nesting compounded an extra trailing
     * blank line — a nested list's own block-separator newline (from
     * [logic.tools.markdown.komponents.markdown.components.MarkdownList.getMarkdown]) got carried
     * into its parent item's content instead of being consumed there, so an item with no text of
     * its own but a 2-level-deep nested sub-list (e.g. after `goDownOneLevel` runs twice, as Tab
     * does) ended in 3 blank lines instead of 1.
     */
    @Test
    fun deeplyNestedListUnderAnEmptyParentItemEndsInExactlyOneBlankLine() {
        val doc = createElement("markdown-document") as MarkdownDocument
        doc.appendChild(
            createElement("markdown-list") {
                appendChild(
                    createElement("markdown-list-item") {
                        innerHTML = "&nbsp;" // the placeholder goDownOneLevel leaves behind on a demoted item
                        appendChild(
                            createElement("markdown-list") {
                                appendChild(
                                    createElement("markdown-list-item") {
                                        textContent = "dsfdsfds"
                                        appendChild(
                                            createElement("markdown-list") {
                                                appendChild(createElement("markdown-list-item") { textContent = "qsdf" })
                                            }
                                        )
                                    }
                                )
                            }
                        )
                    }
                )
            }
        )

        assertEquals("  - \n    - dsfdsfds\n      - qsdf\n\n", doc.getMarkdown())
    }
}
