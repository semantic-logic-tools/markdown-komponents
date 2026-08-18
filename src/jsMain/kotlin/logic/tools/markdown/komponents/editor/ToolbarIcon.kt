package logic.tools.markdown.komponents.editor

import logic.tools.markdown.komponents.BaseWebComponent
import logic.tools.markdown.komponents.element
import org.w3c.dom.Element
import org.w3c.dom.OPEN
import org.w3c.dom.ShadowRootInit
import org.w3c.dom.ShadowRootMode
import logic.tools.markdown.komponents.style

/**
 * Inline SVGs instead of an icon web font (the original used Material Icons via `@font-face`).
 * A font is a network dependency that can silently fail to load, leaving ligature text like
 * "format_bold" visible instead of an icon; these are self-contained and always render.
 *
 * Uses plain SVG shapes/text rather than hand-traced icon paths — easier to get right without
 * being able to preview it, and `currentColor` picks up the button's text color either way.
 */
class ToolbarIcon : BaseWebComponent() {

    private val container: Element

    var icon: String
        get() = getAttribute("icon") ?: ""
        set(value) = setAttribute("icon", value)

    init {
        val shadow = attachShadow(ShadowRootInit(ShadowRootMode.OPEN))
        shadow.style(
            """
            :host {
              display: inline-flex;
              width: 24px;
              height: 24px;
              align-items: center;
              justify-content: center;
              color: inherit;
            }
            span, svg {
              display: block;
              width: 100%;
              height: 100%;
            }
            """.trimIndent()
        )
        container = shadow.element("span")
    }

    override fun attributeChangedCallback(name: String, oldValue: String?, newValue: String?) {
        if (name == "icon") {
            container.innerHTML = svgFor(newValue ?: "")
        }
    }

    private fun svgFor(icon: String): String = when (icon) {
        "bold" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <text x="12" y="17" text-anchor="middle" font-size="15" font-weight="900" font-family="serif">B</text>
            </svg>"""
        "italic" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <text x="12" y="17" text-anchor="middle" font-size="15" font-style="italic" font-family="serif">I</text>
            </svg>"""
        "strikethrough" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="currentColor">
                <text x="12" y="17" text-anchor="middle" font-size="15" font-family="serif" stroke="none">S</text>
                <line x1="4" y1="12" x2="20" y2="12" stroke-width="1.5"/>
            </svg>"""
        "list-bulleted" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <circle cx="4" cy="6" r="1.6"/><rect x="9" y="5" width="11" height="2"/>
                <circle cx="4" cy="12" r="1.6"/><rect x="9" y="11" width="11" height="2"/>
                <circle cx="4" cy="18" r="1.6"/><rect x="9" y="17" width="11" height="2"/>
            </svg>"""
        "list-numbered" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <text x="4" y="8" text-anchor="middle" font-size="7">1</text><rect x="9" y="5" width="11" height="2"/>
                <text x="4" y="14" text-anchor="middle" font-size="7">2</text><rect x="9" y="11" width="11" height="2"/>
                <text x="4" y="20" text-anchor="middle" font-size="7">3</text><rect x="9" y="17" width="11" height="2"/>
            </svg>"""
        "code-inline" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <text x="12" y="17" text-anchor="middle" font-size="15" font-family="monospace">{ }</text>
            </svg>"""
        "break" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <rect x="3" y="11" width="18" height="2.5"/>
            </svg>"""
        "insert-photo" ->
            """<svg viewBox="0 -960 960 960" fill="currentColor" stroke="none">
                <path d="M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5T840-760v560q0 33-23.5 56.5T760-120H200Zm0-80h560v-560H200v560Zm40-80h480L570-480 450-320l-90-120-120 160Zm-40 80v-560 560Z"/>
            </svg>"""
        "insert-link" ->
            """<svg viewBox="0 -960 960 960" fill="currentColor" stroke="none">
                <path d="M440-280H280q-83 0-141.5-58.5T80-480q0-83 58.5-141.5T280-680h160v80H280q-50 0-85 35t-35 85q0 50 35 85t85 35h160v80ZM320-440v-80h320v80H320Zm200 160v-80h160q50 0 85-35t35-85q0-50-35-85t-85-35H520v-80h160q83 0 141.5 58.5T880-480q0 83-58.5 141.5T680-280H520Z"/>
            </svg>"""
        "code-block" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <text x="12" y="17" text-anchor="middle" font-size="12" font-family="monospace">&lt;/&gt;</text>
            </svg>"""
        "quote" ->
            """<svg viewBox="0 0 24 24" fill="currentColor" stroke="none">
                <text x="12" y="19" text-anchor="middle" font-size="24" font-family="serif">"</text>
            </svg>"""
        else -> ""
    }
}
