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

class MarkdownNumericList : ContainerElement(), MarkdownElementWithLevel, MarkdownElementEscapeByBackspace {
    override val mustBeDirectChildOfDocument = false

    var ordered: Boolean
        get() = getAttribute("ordered") == "true"
        set(value) = setAttribute("ordered", value.toString())

    var start: Int?
        get() = getAttribute("start")?.toIntOrNull()
        set(value) = if (value == null) removeAttribute("start") else setAttribute("start", value.toString())

    init {
        attachShadow(ShadowRootInit(ShadowRootMode.OPEN)).apply {
            style(
                """
                :host {
                  /* fallback for browsers without ::marker { content } support */
                  list-style-type: decimal;
                  /* a real <ol> gets a fresh counter scope per nesting level for free (it's baked
                     into the UA stylesheet); a custom element doesn't, so this does it explicitly —
                     without it, nested lists just continue the outer count instead of showing 1.1 */
                  counter-reset: numbered-item;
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
        val list = document.createElement("markdown-numeric-list")
        val item = document.createElement("markdown-numeric-list-item")
        item.innerHTML = child.innerHTML
        list.appendChild(item)
        child.innerHTML = "&nbsp"
        child.appendChild(list)
    }

    override fun goUpOneLevel(child: Element?) {
        if (child == null) return
        val nextUp = parentElement?.closest("markdown-numeric-list-item") ?: return
        val nodes = childNodes.asList()
        val indexOfChild = nodes.indexOf(child)
        nodes.drop(indexOfChild).forEach { nextUp.after(it) }
    }

    /**
     * Turns [child] into a plain paragraph sitting right where the list item was, instead of a
     * numbered bullet — matching the "empty bullet -> plain line" convention of Word/Outlook/Teams.
     * Any items after [child] keep their own numbering, split off into a second list right after
     * the paragraph (continuing the original count via `start`) so the split doesn't merge unrelated
     * content together.
     */
    override fun escapeByBackspace(child: Element?) {
        if (child == null) return
        val nodes = childNodes.asList()
        val indexOfChild = nodes.indexOf(child)
        if (indexOfChild < 0) return

        val paragraph = document.createElement("markdown-paragraph")
        child.childNodes.asList().toList().forEach { paragraph.appendChild(it) }

        if (indexOfChild < nodes.size - 1) {
            val rest = document.createElement("markdown-numeric-list") as MarkdownNumericList
            rest.ordered = ordered
            rest.start = (start ?: 1) + indexOfChild + 1
            nodes.drop(indexOfChild + 1).forEach { rest.appendChild(it) }
            after(rest)
        }
        after(paragraph)
        child.remove()
        if (childNodes.length == 0) remove()
    }
}
