package com.apkportfolio.app.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.mikepenz.markdown.compose.LocalImageTransformer
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer

private val GitHubLinkLight = Color(0xFF0969DA)
private val GitHubLinkDark = Color(0xFF58A6FF)

private val GitHubCodeBlockBgLight = Color(0xFFF6F8FA)
private val GitHubCodeBlockBgDark = Color(0xFF161B22)

private val GitHubInlineCodeBgLight = Color(0x26AFB8C1)
private val GitHubInlineCodeBgDark = Color(0x4D6E7681)

private val GitHubCodeTextLight = Color(0xFF1F2328)
private val GitHubCodeTextDark = Color(0xFFE6EDF3)

private val GitHubDividerLight = Color(0xFFD0D7DE)
private val GitHubDividerDark = Color(0xFF30363D)

private class CoilImageTransformer(private val context: android.content.Context) : ImageTransformer {
    @Composable
    override fun transform(link: String): ImageData {
        val painter = rememberAsyncImagePainter(
            ImageRequest.Builder(context)
                .data(link)
                .crossfade(true)
                .build()
        )
        return ImageData(painter)
    }
}

@Composable
fun MarkdownContent(
    content: String?,
    placeholderText: String = "No README available."
) {
    if (content.isNullOrBlank()) {
        Text(
            text = placeholderText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline
        )
    } else {
        val darkTheme = isSystemInDarkTheme()
        val context = LocalContext.current

        val colors = markdownColor(
            linkText = if (darkTheme) GitHubLinkDark else GitHubLinkLight,
            codeText = if (darkTheme) GitHubCodeTextDark else GitHubCodeTextLight,
            codeBackground = if (darkTheme) GitHubCodeBlockBgDark else GitHubCodeBlockBgLight,
            inlineCodeText = if (darkTheme) GitHubCodeTextDark else GitHubCodeTextLight,
            inlineCodeBackground = if (darkTheme) GitHubInlineCodeBgDark else GitHubInlineCodeBgLight,
            dividerColor = if (darkTheme) GitHubDividerDark else GitHubDividerLight,
        )

        CompositionLocalProvider(
            LocalImageTransformer provides CoilImageTransformer(context)
        ) {
            Markdown(
                content = content,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
