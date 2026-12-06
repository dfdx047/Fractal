package dev.dfd.fractal.about

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LicenseDialog
import com.mikepenz.aboutlibraries.ui.compose.m3.LicenseDialogBody
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.util.author
import dev.dfd.fractal.BuildConfig
import dev.dfd.fractal.R
import dev.dfd.fractal.common.sound.withSfx
import dev.dfd.fractal.common.ui.components.ScreenContentLazy
import dev.dfd.fractal.common.ui.fractal.FractalScreen
import dev.dfd.fractal.common.ui.fractal.SectionTitle
import dev.dfd.fractal.common.ui.fractal.SettingsNavRow
import dev.dfd.fractal.common.ui.fractal.SierpinskiMark
import dev.dfd.fractal.common.ui.fractal.focusRing
import dev.dfd.fractal.common.ui.fractal.gamepadConfirm
import dev.dfd.fractal.common.ui.fractal.screenFocusItem
import dev.dfd.fractal.common.ui.icons.FractalIcons
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.common.ui.localization.trNoop
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.common.ui.theme.fractalSurface
import dev.dfd.fractal.common.ui.theme.themedPanel

typealias AboutLibrary = com.mikepenz.aboutlibraries.entity.Library

private data class CommunityLink(
    val title: String,
    val subtitle: String,
    val url: String,
    @DrawableRes val iconRes: Int,
    val brandTint: Color,
)

private const val YOUTUBE_URL = "https://www.youtube.com/@DFDX47"
private const val DISCORD_URL = "https://discord.gg/6XXxT547Qx"
private const val KOFI_URL = "https://ko-fi.com/dfdx047"
private const val GITHUB_URL = "https://github.com/dfdx047/Fractal"

@Composable
fun AboutCemuScreen(
    navigateBack: () -> Unit,
    goToLibraries: () -> Unit = {},
) {
    val context = LocalContext.current
    val colors = FractalTheme.colors

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    val links = listOf(
        CommunityLink(
            title = "YouTube",
            subtitle = "@DFDX47",
            url = YOUTUBE_URL,
            iconRes = R.drawable.ic_brand_youtube,
            brandTint = Color(0xFFFF3B30),
        ),
        CommunityLink(
            title = "Discord",
            subtitle = tr("Official server"),
            url = DISCORD_URL,
            iconRes = R.drawable.ic_brand_discord,
            brandTint = Color(0xFF5865F2),
        ),
        CommunityLink(
            title = "Ko-fi",
            subtitle = tr("Support the project"),
            url = KOFI_URL,
            iconRes = R.drawable.ic_brand_kofi,
            brandTint = Color(0xFF29ABE0),
        ),
        CommunityLink(
            title = "GitHub",
            subtitle = "dfdx047/Fractal",
            url = GITHUB_URL,
            iconRes = R.drawable.ic_brand_github,
            brandTint = colors.text,
        ),
    )

    FractalScreen(title = tr("About Fractal"), onBack = navigateBack) {
        Column(
            Modifier
                .fillMaxWidth()
                .themedPanel()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(FractalTheme.shapes.card)
                        .background(colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    SierpinskiMark(Modifier.size(30.dp), color = colors.accent)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.text,
                    )
                    Text(
                        text = tr("Version: {0}", BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accent,
                    )
                    Text(
                        text = tr("Wii U emulator for Android"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
            Text(
                text = tr("Based on Cemu and on the Cemu Android port by SSimco. Not affiliated with Nintendo."),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        SectionTitle(tr("Community & links"))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 420.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                links.chunked(columns).forEach { row ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { link ->
                            CommunityLinkCard(
                                link = link,
                                onClick = { openUrl(link.url) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        SectionTitle(tr("Credits & licenses"))
        SettingsNavRow(
            title = tr("Libraries & legal notices"),
            description = tr("Original authors, disclaimer and open-source licenses"),
            icon = FractalIcons.Info,
            onClick = goToLibraries,
        )
    }
}

@Composable
private fun CommunityLinkCard(
    link: CommunityLink,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FractalTheme.colors
    val shape = FractalTheme.shapes.card
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier
            .focusRing(focused, shape, gap = 2.dp)
            .clip(shape)
            .fractalSurface(shape, FractalTheme.surface, if (focused) colors.surfaceHigh else null)
            .screenFocusItem()
            .gamepadConfirm(withSfx(action = onClick))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = withSfx(action = onClick),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(FractalTheme.shapes.chip)
                .background(link.brandTint.copy(alpha = 0.16f))
                .border(1.dp, link.brandTint.copy(alpha = 0.35f), FractalTheme.shapes.chip),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = link.iconRes),
                contentDescription = link.title,
                tint = link.brandTint,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = link.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = link.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = FractalIcons.Shortcut,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutLibrariesScreen(navigateBack: () -> Unit) {
    var openLicenseDialog by remember { mutableStateOf<AboutLibrary?>(null) }
    val libraries by produceLibraries(R.raw.aboutlibraries)
    val libs = libraries?.libraries ?: emptyList()
    val colors = FractalTheme.colors
    val bottomInset = WindowInsets.systemBars
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        .asPaddingValues()

    ScreenContentLazy(
        appBarText = tr("Libraries & legal notices"),
        navigateBack = navigateBack,
        contentModifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 24.dp + bottomInset.calculateBottomPadding(),
            ),
        contentVerticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AboutCard {
                Text(
                    text = tr("Cemu original authors: {0}", stringResource(R.string.cemu_original_authors)),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.text,
                )
                Text(
                    text = tr("Fractal is based on Cemu and on the Cemu Android port by SSimco."),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                CemuWebsite()
                HorizontalDivider(
                    Modifier.padding(vertical = 4.dp),
                    color = colors.border.copy(alpha = 0.55f),
                )
                Text(
                    text = tr("Fractal is a Wii U emulator.\n\nWii and Wii U are trademarks of Nintendo.\nFractal is not affiliated with Nintendo."),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        item {
            AboutCard {
                Text(
                    text = tr("Used libraries:"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.height(4.dp))
                UsedLibraries.forEach { Library(it) }
            }
        }

        item {
            Text(
                text = tr("Kotlin libraries:"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.accent,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }

        items(items = libs) { lib ->
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            val shape = FractalTheme.shapes.card
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRing(focused, shape, gap = 2.dp)
                    .clip(shape)
                    .fractalSurface(shape, FractalTheme.surface, if (focused) colors.surfaceHigh else null)
                    .screenFocusItem()
                    .gamepadConfirm(withSfx { openLicenseDialog = lib })
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = withSfx { openLicenseDialog = lib },
                    )
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = lib.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = lib.artifactVersion ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
                if (lib.author.isNotBlank()) {
                    Text(
                        text = lib.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    lib.licenses.forEach { license ->
                        Card {
                            Text(
                                text = license.name,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    openLicenseDialog?.let { library ->
        LicenseDialog(
            library = library,
            body = { lib, _ ->
                LicenseDialogBody(
                    library = lib,
                    colors = LibraryDefaults.libraryColors(),
                    modifier = Modifier.padding(4.dp),
                )
            },
            onDismiss = { openLicenseDialog = null },
            confirmText = tr("OK"),
        )
    }
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    SelectionContainer {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .themedPanel()
                .padding(16.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun CemuWebsite() {
    Text(
        buildAnnotatedString {
            withLink(
                LinkAnnotation.Url(
                    stringResource(R.string.cemu_website),
                    TextLinkStyles(
                        style = SpanStyle(
                            color = FractalTheme.colors.accent,
                            textDecoration = TextDecoration.Underline,
                        ),
                    ),
                )
            ) {
                append(stringResource(R.string.cemu_website))
            }
        }
    )
}

@Composable
private fun Library(library: Library) {
    val (name, source) = library
    Text(
        buildAnnotatedString {
            append(name)
            append(" (")
            withLink(
                LinkAnnotation.Url(
                    source.url,
                    TextLinkStyles(
                        style = SpanStyle(
                            color = FractalTheme.colors.accent,
                            textDecoration = TextDecoration.Underline,
                        ),
                    ),
                )
            ) {
                append(source.name?.let { tr(it) } ?: source.url)
            }
            append(")")
        },
        style = MaterialTheme.typography.bodySmall,
        color = FractalTheme.colors.textSecondary,
    )
}

private data class LibrarySource(val url: String, val name: String? = null)

private data class Library(
    val text: String,
    val source: LibrarySource,
) {
    constructor(text: String, url: String) : this(text, LibrarySource(url))
}

private val UsedLibraries: List<Library> = listOf(
    Library("zlib", "https://www.zlib.net"),
    Library("OpenSSL", "https://www.openssl.org"),
    Library("libcurl", "https://curl.haxx.se/libcurl"),
    Library("imgui", "https://github.com/ocornut/imgui"),
    Library("fontawesome", "https://github.com/FortAwesome/Font-Awesome"),
    Library("boost", "https://www.boost.org"),
    Library("libusb", "https://libusb.info"),
    Library("AMD FidelityFX Super Resolution 1.0", "https://github.com/GPUOpen-Effects/FidelityFX-FSR"),
    Library("Snapdragon Game Super Resolution", "https://github.com/quic/snapdragon-gsr"),
    Library("Space Grotesk (OFL)", "https://github.com/floriankarsten/space-grotesk"),
    Library("Inter (OFL)", "https://github.com/rsms/inter"),
    // the performance HUD (emulation/hud) is based on WinlatorHUD
    Library("Winlator-Ludashi performance HUD by StevenMXZ (GPL-3.0)", "https://github.com/StevenMXZ/Winlator-Ludashi"),
    Library(
        "Modified ih264 from Android project",
        LibrarySource(
            "https://github.com/cemu-project/Cemu/tree/main/dependencies/ih264d",
            trNoop("Source"),
        )
    )
)
