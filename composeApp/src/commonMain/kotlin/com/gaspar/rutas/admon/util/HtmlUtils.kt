package com.gaspar.rutas.admon.util

fun htmlToWhatsAppMarkdown(html: String?): String {
    if (html.isNullOrBlank()) return ""

    var text = html

    // Replace line breaks and paragraphs with newlines
    text = text.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
    text = text.replace(Regex("<p.*?>", RegexOption.IGNORE_CASE), "")

    // Lists
    text = text.replace(Regex("<li>", RegexOption.IGNORE_CASE), "- ")
    text = text.replace(Regex("</li>", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("</?ul.*?>", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("</?ol.*?>", RegexOption.IGNORE_CASE), "\n")

    // Bold
    text = text.replace(Regex("</?b>", RegexOption.IGNORE_CASE), "*")
    text = text.replace(Regex("</?strong>", RegexOption.IGNORE_CASE), "*")

    // Italic
    text = text.replace(Regex("</?i>", RegexOption.IGNORE_CASE), "_")
    text = text.replace(Regex("</?em>", RegexOption.IGNORE_CASE), "_")

    // Strikethrough
    text = text.replace(Regex("</?s>", RegexOption.IGNORE_CASE), "~")
    text = text.replace(Regex("</?strike>", RegexOption.IGNORE_CASE), "~")
    text = text.replace(Regex("</?del>", RegexOption.IGNORE_CASE), "~")

    // Remove all remaining HTML tags
    text = text.replace(Regex("<[^>]+>"), "")

    // Unescape HTML entities
    text = text.replace("&nbsp;", " ")
    text = text.replace("&amp;", "&")
    text = text.replace("&lt;", "<")
    text = text.replace("&gt;", ">")
    text = text.replace("&quot;", "\"")
    text = text.replace("&#39;", "'")

    // Clean up multiple newlines
    text = text.replace(Regex("\\n{3,}"), "\n\n")

    return text.trim()
}
