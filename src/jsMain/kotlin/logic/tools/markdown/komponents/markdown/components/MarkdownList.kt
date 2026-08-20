package logic.tools.markdown.komponents.markdown.components

import kotlinx.browser.document
import logic.tools.markdown.komponents.markdown.ContainerElement
import logic.tools.markdown.komponents.markdown.MarkdownElementEscapeByBackspace
import logic.tools.markdown.komponents.markdown.MarkdownElementWithLevel
import org.w3c.dom.Element
import org.w3c.dom.OPEN
import org.w3c.dom.ShadowRootInit
import org.w3c.dom.ShadowRootMode
import org.w3c.dom.asList
import logic.tools.markdown.komponents.slot
import logic.tools.markdown.komponents.style

class MarkdownList : ContainerElement(), MarkdownElementWithLevel, MarkdownElementEscapeByBackspace {
    override val mustBeDirectChildOfDocument = false

    var ordered: Boolean
        get() = getAttribute("ordered") == "true"
        set(value) = setAttribute("ordered", value.toString())

    init {
        attachShadow(ShadowRootInit(ShadowRootMode.OPEN)).apply {
            style(
                """
                :host {
                  counter-reset: section;
                }
                :host ::slotted(*) {
                  display: list-item;
                }
                :host([ordered='true']) ::slotted(*) {
                  list-style-type: decimal;
                }
                """.trimIndent()
            )
            slot()
        }
    }

    override fun getMarkdown(): String = super.getMarkdown() + "\n"

    override fun containsMarkdownTextContent(): Boolean = false

    override fun goDownOneLevel(child: Element?) {
        if (child == null) return
        val list = document.createElement("markdown-list")
        val item = document.createElement("markdown-list-item")
        item.innerHTML = child.innerHTML
        list.appendChild(item)
        child.innerHTML = "&nbsp"
        child.appendChild(list)
    }

    override fun goUpOneLevel(child: Element?) {
        if (child == null) return
        val nextUp = parentElement?.closest("markdown-list-item") ?: return
        // snapshot first: `after` moves nodes out of this element's live childNodes as it goes
        val nodes = childNodes.asList()
        val indexOfChild = nodes.indexOf(child)
        nodes.drop(indexOfChild).forEach { nextUp.after(it) }
    }

    /**
     * Turns [child] into a plain paragraph sitting right where the list item was, instead of a
     * bullet — matching the "empty bullet -> plain line" convention of Word/Outlook/Teams. Any
     * items after [child] keep their own bullet, split off into a second list right after the
     * paragraph so the split doesn't merge unrelated content together.
     */
    override fun escapeByBackspace(child: Element?) {
        if (child == null) return
        val nodes = childNodes.asList()
        val indexOfChild = nodes.indexOf(child)
        if (indexOfChild < 0) return

        val paragraph = document.createElement("markdown-paragraph")
        child.childNodes.asList().toList().forEach { paragraph.appendChild(it) }

        if (indexOfChild < nodes.size - 1) {
            val rest = document.createElement("markdown-list") as MarkdownList
            rest.ordered = ordered
            nodes.drop(indexOfChild + 1).forEach { rest.appendChild(it) }
            after(rest)
        }
        after(paragraph)
        child.remove()
        if (childNodes.length == 0) remove()
    }
}
