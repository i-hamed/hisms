package com.hisms.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
private val linkRegex = Regex("""https?://\S+|\*[0-9*]+#""")

/** Right-to-left when the text has Persian letters, otherwise left-to-right. */
fun directionOf(text: String): LayoutDirection =
    if (persianChars.containsMatchIn(text)) LayoutDirection.Rtl else LayoutDirection.Ltr

/**
 * The message text with two kinds of tappable parts:
 * web links open in the browser, and dial codes such as *100*1# open the phone app.
 */
fun linkifiedBody(body: String, context: Context, linkColor: Color = Blue): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (match in linkRegex.findAll(body)) {
        append(body.substring(last, match.range.first))
        val raw = match.value
        val isUrl = raw.startsWith("http")
        // Trailing punctuation is not part of the link.
        val target = if (isUrl) raw.trimEnd('.', ',', ')', '!', '?', '؛', '،') else raw
        val link = LinkAnnotation.Clickable(
            tag = target,
            styles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
            linkInteractionListener = {
                val intent = if (isUrl) {
                    Intent(Intent.ACTION_VIEW, Uri.parse(target))
                } else {
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + target.replace("#", "%23")))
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
