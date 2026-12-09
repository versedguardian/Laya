package com.music.laya.ui.components

import com.music.laya.sharedui.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * The pill-shaped search field used at the top of the search page — a
 * magnifier that doubles as the submit button, a hint that gives way to typed
 * text, and a clear button once there is something to clear. Reused wherever
 * else the app needs the same "search this" affordance, such as filtering the
 * settings list.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester = remember { FocusRequester() },
    /** What the empty field says it is for — the one part that changes per screen. */
    placeholder: String = stringResource(Res.string.search_hint),
    modifier: Modifier = Modifier,
    /** The field's outline: the shared 11dp corners, or a full pill where the page wants one. */
    shape: Shape = RoundedCornerShape(11.dp),
    /** Drawn at the very end, after the clear button — the voice search mic. */
    trailing: (@Composable () -> Unit)? = null,
    /**
     * The field's fill. Null keeps the shared surfaceVariant; the settings
     * page passes its card fill so the field stays visible against the
     * grouped page (patch 14 moves that page to the same grey).
     */
    containerColor: Color? = null,
    /**
     * The grey scope suffix the results field paints after the query —
     * " in Addons", " in YouTube", " in Library". Null on the landing
     * field, which has no scope to state. Paint only: the value the field
     * reports stays the query alone.
     */
    scopeText: String? = null,
    /** The field's height; the search page passes the reference 44 pt. */
    height: Dp = 46.dp,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var fieldFocused by remember { mutableStateOf(false) }
    // The scope suffix is painted in the secondary label colour, and the
    // colour is read here — not inside the transformation — so a theme
    // change still repaints it: a CompositionLocal read inside remember's
    // factory would go stale. The theme's light onSurfaceVariant is the
    // tertiary value, so the suffix reads [searchSecondaryLabel] instead.
    val scopeColor = searchSecondaryLabel()
    val scopeTransformation = remember(scopeText, scopeColor) {
        object : VisualTransformation {
            override fun filter(text: AnnotatedString): TransformedText {
                val suffix = scopeText
                if (suffix == null || text.text.isEmpty()) {
                    return TransformedText(text, OffsetMapping.Identity)
                }
                val merged = AnnotatedString(
                    text = text.text + suffix,
                    spanStyles = listOf(
                        AnnotatedString.Range(
                            SpanStyle(color = scopeColor),
                            text.text.length,
                            text.text.length + suffix.length,
                        ),
                    ),
                )
                return TransformedText(
                    merged,
                    object : OffsetMapping {
                        override fun originalToTransformed(offset: Int): Int = offset
                        override fun transformedToOriginal(offset: Int): Int =
                            offset.coerceAtMost(text.text.length)
                    },
                )
            }
        }
    }
    // Both ways of saying "search this" do the same two things, so they're
    // written once here rather than twice.
    val submit = {
        onSubmit()
        focusManager.clearFocus()
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Fixed height prevents the row from growing when text is entered
            .height(height)
            .background(containerColor ?: MaterialTheme.colorScheme.surfaceVariant, shape)
            // Asymmetric: the magnifier is a button now and wants a real touch
            // target, so it's given the room by pulling the field's own start
            // padding in rather than by pushing the glyph and the text along.
            // 6 dp in puts the magnifier's centre 22 dp from the field edge
            // and the text 40 dp from it, as the reference field measures.
            .padding(start = 6.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The search button. It reads as one — a magnifier at the head of a
        // text field is the search affordance on every platform — and now that
        // pressing it is the only thing that runs a search, leaving it
        // decorative would mean the keyboard's own key was the single way in.
        Icon(
            Icons.Rounded.Search,
            contentDescription = stringResource(Res.string.search),
            tint = searchSecondaryLabel(),
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(enabled = query.isNotBlank(), onClick = submit)
                .padding(6.dp),
        )
        Spacer(Modifier.width(2.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = searchSecondaryLabel(),
                    // A narrow field (the phone's, beside the account photo)
                    // must cut the hint short, not wrap it out of the pill.
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                // The scope suffix shows only while the field is not being
                // edited: tapping in to edit shows the plain query, and
                // submitting (which clears focus) brings the scope back
                // with the results.
                visualTransformation = if (scopeText != null && query.isNotEmpty() && !fieldFocused) {
                    scopeTransformation
                } else {
                    VisualTransformation.None
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { fieldFocused = it.isFocused },
            )
        }
        // Emptying the field is also how the recent searches are got back to,
        // so it needs to be one tap rather than a held backspace.
        if (query.isNotEmpty()) {
            // The reference clear control: a filled 17 pt circle with an X
            // in it — white with a dark X in the dark appearance, grey with
            // a white X in the light one. The 28 dp touch target stays; only
            // the disc inside it is painted.
            val dark = isSystemInDarkTheme()
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable {
                        onQueryChange("")
                        // Clearing is an edit, not a dismissal: leave the user
                        // ready to immediately type their next search.
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(if (dark) Color.White else Color(0xFF8E8E93)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.clear_search),
                        tint = if (dark) Color(0xFF3C3C43) else Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        trailing?.invoke()
    }
}
