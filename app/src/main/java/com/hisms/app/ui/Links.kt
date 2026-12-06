package com.hisms.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.LayoutDirection

private val persianChars = Regex("[\u0600-\u06FF]")

/**
 * Things in a message that can be tapped:
 * - full web links (https://...)
 * - web addresses without https (my.irancell.ir)
 * - short codes such as *100*1# or #815*
 * - mobile numbers such as 09123456789 or +98...
 */
private val linkRegex = Regex(
    """https?://\S+""" +
        """|(?<![\w@.])(?:[a-z0-9-]+\.)+(?:ir|com|net|org|info|app|io|me|co)(?![\w-])(?:/\S*)?""" +
        """|[*#][0-9*#]{2,}[*#]""" +
        """|(?<!\d)(?:\+?98|0)9\d{9}(?!\d)""" +
        """|\+\d{10,15}""",
    RegexOption.IGNORE_CASE
)

/** Right-to-left when the text has Persian letters, otherwise left-to-right. */
fun directionOf(text: String): LayoutDirection =
    if (persianChars.containsMatchIn(text)) LayoutDirection.Rtl else LayoutDirection.Ltr

/** The message text with tappable links, codes and numbers. */
fun linkifiedBody(body: String, context: Context, linkColor: Color = Blue): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (match in linkRegex.findAll(body)) {
        append(body.substring(last, match.range.first))
        val raw = match.value
        // Trailing punctuation is not part of the link. USSD codes keep their closing * or #.
        val isCode = raw.startsWith("*") || raw.startsWith("#")
        val target = if (isCode) raw else raw.trimEnd('.', ',', ')', '!', '?', '؛', '،', ':')
        val link = LinkAnnotation.Clickable(
            tag = target,
            styles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
            linkInteractionListener = {
                val intent = when {
                    target.startsWith("http", ignoreCase = true) ->
                        Intent(Intent.ACTION_VIEW, Uri.parse(target))
                    isCode ->
                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + target.replace("#", "%23")))
                    target[0].isDigit() || target.startsWith("+") ->
                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:$target"))
                    else ->
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://$target"))
                }
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        )
        withLink(link) { append(target) }
        append(raw.substring(target.length))
        last = match.range.last + 1
    }
    append(body.substring(last))
}

/** A plain text line whose direction follows its own language. */
@Composable
fun DirectionalText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    CompositionLocalProvider(LocalLayoutDirection provides directionOf(text)) {
        Text(text, modifier = modifier, style = style, color = color, maxLines = maxLines, overflow = overflow)
    }
}
