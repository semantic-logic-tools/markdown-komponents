package logic.tools.markdown.komponents.editor

import kotlinx.browser.document
import org.w3c.dom.DocumentFragment
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.w3c.dom.Text
import org.w3c.dom.asList

/**
 * Best-effort conversion of clipboard `text/html` (pasted from outside this editor, where no
 * `text/markdown` is available) into this library's own `<markdown-*>` elements, covering only the
 * essentials: bold/italic, links and images. Anything else (spans, fonts, colors, lists, tables,
 * ...) is unwrapped down to its text content rather than carried over, which is what actually
 * fixes the "pasted text keeps the source's font forever" bug report this was written for.
 *
 * This builds target DOM nodes directly rather than producing a markdown *string* and handing it
 * to [BaseMarkdownDocument.parser]: a text node's content is copied verbatim into a fresh
 * `Text` node and never re-serialized through any markdown/HTML syntax scanner, so there's nothing
 * for a renderer's autolink/emphasis/raw-HTML heuristics to misfire on — no escaping scheme is
 * needed at all (earlier attempts at a markdown-string version needed backslash escapes, then HTML
 * entities, then an entity-encoded `:` just to stop one renderer's bare-URL autolinker from
 * swallowing a Turtle/RDF `<http://example.org/x#>` prefix; going straight to DOM sidesteps that
 * whole class of problem instead of chasing it further).
 */
internal fun htmlToMarkdownFragment(html: String): DocumentFragment {
    val container = document.createElement("div")
    container.innerHTML = html
    val fragment = document.createDocumentFragment()
    var currentParagraph = document.createElement("markdown-paragraph")
    fun flushParagraphIfNonEmpty() {
        if (currentParagraph.hasChildNodes()) fragment.appendChild(currentParagraph)
        currentParagraph = document.createElement("markdown-paragraph")
    }
    container.childNodes.asList().forEach { topLevelNode ->
        convertInlineNode(topLevelNode).forEach { currentParagraph.appendChild(it) }
        if (topLevelNode is Element && topLevelNode.tagName.lowercase() in setOf("p", "div")) {
            flushParagraphIfNonEmpty()
        }
    }
    flushParagraphIfNonEmpty()
    return fragment
}

private fun convertInlineNode(node: Node): List<Node> = when {
    node is Text -> listOf(document.createTextNode(node.textContent ?: ""))
    node is Element -> {
        val children = node.childNodes.asList().flatMap { convertInlineNode(it) }
        when (node.tagName.lowercase()) {
            "b", "strong" -> if (children.isEmpty()) children else listOf(wrapChildren("markdown-strong", children))
            "i", "em" -> if (children.isEmpty()) children else listOf(wrapChildren("markdown-emphasis", children))
            "a" -> node.getAttribute("href")?.takeIf { it.isNotEmpty() }
                ?.let { href -> listOf(wrapChildren("markdown-link", children).apply { setAttribute("destination", href) }) }
                ?: children
            "img" -> node.getAttribute("src")?.takeIf { it.isNotEmpty() }?.let { src ->
                listOf(
                    document.createElement("markdown-image").apply {
                        setAttribute("destination", src)
                        node.getAttribute("title")?.let { setAttribute("title", it) }
                        textContent = node.getAttribute("alt") ?: ""
                    }
                )
            } ?: emptyList()
            "br" -> listOf(document.createElement("br"))
            "script", "style" -> emptyList()
            // an unrecognized tag (span, font, ul, table, ...) isn't part of the "essentials" this
            // fallback preserves - keep its converted text/inline content, drop the wrapper itself.
            else -> children
        }
    }
    else -> emptyList()
}

private fun wrapChildren(tagName: String, children: List<Node>): Element =
    document.createElement(tagName).apply { children.forEach { appendChild(it) } }
