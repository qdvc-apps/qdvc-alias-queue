package qdvc.aliasqueue.android.app.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import qdvc.aliasqueue.android.app.util.DateFormatting
import java.time.ZoneId
import java.util.Locale

/**
 * Inner screens sit inside the app's bottom bar, which owns the bottom edge.
 * Each inset edge has exactly one owner (spec B2): the screen's TopAppBar owns
 * the top, the bottom NavigationBar owns the bottom. A Scaffold that does not use
 * this is announcing that it is full-screen (Settings, Show large).
 */
val topOnlyInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.only(WindowInsetsSides.Top)

/** Top bars use the same plain surface as the bottom bar, scrolled or not. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun appBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.surface,
    scrolledContainerColor = MaterialTheme.colorScheme.surface,
)

/** A friendly message for a surface with nothing to show, with an optional action. */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(20.dp))
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

/** A small label above a group of rows or a field. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp),
    )
}

/**
 * An email address, always on one line.
 *
 * Addresses have no spaces, so an ordinary Text breaks them at an arbitrary
 * character when they don't fit, and a broken address is easy to misread or
 * mistype. Instead the text shrinks, in half-sp steps, from [style]'s size down
 * to [minFontSize] until it fits; only past that is it cut with an ellipsis.
 *
 * Auto-sizing is only offered by foundation's BasicText, not Material's Text.
 * BasicText reads neither LocalContentColor nor LocalTextStyle, so the colour is
 * resolved here explicitly: without it the text would be black in dark mode.
 */
@Composable
fun AddressText(
    address: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Start,
    minFontSize: TextUnit = 10.sp,
) {
    val resolved = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    BasicText(
        text = address,
        modifier = modifier,
        style = style.copy(fontFamily = FontFamily.Monospace, textAlign = textAlign),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = { resolved },
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = style.fontSize,
            stepSize = 0.5.sp,
        ),
    )
}

/** A text button with a leading icon, for actions that need a visible label. */
@Composable
fun IconLabelButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(label)
    }
}

/** Formats record times in the device's zone, locale and 12/24-hour preference. */
@Composable
fun rememberWhenFormatter(): (Long) -> String {
    val context = LocalContext.current
    val is24 = DateFormat.is24HourFormat(context)
    return remember(is24) {
        { millis ->
            DateFormatting.describe(
                epochMillis = millis,
                nowMillis = System.currentTimeMillis(),
                zone = ZoneId.systemDefault(),
                locale = Locale.getDefault(),
                is24Hour = is24,
            )
        }
    }
}
