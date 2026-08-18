@file:OptIn(ExperimentalJsExport::class)

package logic.tools.markdown.komponents.markdown

import logic.tools.markdown.komponents.Selection
import org.w3c.dom.HTMLBRElement
import org.w3c.dom.asList

@JsExport
abstract class InlineElement : MarkdownComponent() {
    override val mustBeDirectChildOfDocument = false

    /*
      normalize for an inline element consists of finding <br>s and:
      - create a new element of the same type with the content after the <br>
      - move the <br> to the parent, next to this
      - move the content after (now in the newly created element) to the parent, after the <br>

      <parent>content1 <inline>content2 <br/> content3</inline> content4</parent>
          becomes
      <parent>content1 <inline>content2 </inline><br/><inline> content3</inline> content4</parent>

      It is up to the parent to deal with the <br> at this point.
    */
    override fun normalizeContent(): Boolean {
        val next = nextSibling
        if (mergeSameSiblings() && next is InlineElement && tagName == next.tagName) {
            next.childNodes.asList().toList().forEach { appendChild(it) }
            parentNode?.removeChild(next)
            normalizeContent()
            return true
        }
        childNodes.asList().forEach { content ->
            if (content is HTMLBRElement) {
                pushBreakAndNodesAfterToParent(content)
                return true
            } else if (content is MarkdownComponent) {
                if (content.normalizeContent()) return normalizeContent()
            } else if (normalizeUnknownChild(content)) {
                return true
            }
        }
        return false
    }

    open fun mergeSameSiblings(): Boolean = false

    override fun getMarkdown(): String = getMarkdownWithTextForElement()

    /**
     * Wraps this element's content in `marker` on both sides. CommonMark forbids whitespace
     * touching the inside of an emphasis/strong/strike delimiter, so any leading/trailing
     * whitespace can't stay inside the markers — but it also can't just be discarded: a real
     * double-click word-selection commonly includes a trailing space, and bolding that selection
     * must not silently eat the space between this word and the next. Move it outside the markers
     * instead of trimming it away.
     */
    protected fun wrapMarkdownContentIn(marker: String): String {
        val content = getMarkdownWithTextForElement()
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return marker + marker
        val leading = content.take(content.length - content.trimStart().length)
        val trailing = content.takeLast(content.length - content.trimEnd().length)
        return leading + marker + trimmed + marker + trailing
    }

    override fun mergeWithPrevious(currentSelection: Selection?) {
        (parentNode as? MarkdownComponent)?.mergeWithPrevious(currentSelection)
    }

    override fun mergeNextIn() {
        (parentNode as? MarkdownComponent)?.mergeNextIn()
    }
}

@JsExport
abstract class TerminalInlineElement : MarkdownComponent()
