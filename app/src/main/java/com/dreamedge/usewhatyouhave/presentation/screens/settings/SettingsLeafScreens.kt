package com.dreamedge.usewhatyouhave.presentation.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.coreUtils.core.AppLanguageModel
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * The language picker. The same screen serves two jobs, which is why [firstRun] exists
 * rather than there being two of them: on first launch it is the welcome step and has no
 * back button, and from Settings it is an ordinary pushed screen.
 *
 * Selection is applied on tap, not on Continue — the whole point is to see the app change
 * into the language you just chose before you commit to it.
 */
@Composable
fun LanguageScreen(
    currentCode: String,
    onSelect: (AppLanguageModel) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    firstRun: Boolean = false,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            if (!firstRun) {
                item("bar") {
                    UTopBar(
                        title = stringResource(R.string.settings_language),
                        onBack = onBack,
                        backContentDescription = stringResource(R.string.action_back),
                        modifier = Modifier.padding(horizontal = Spacing.s20),
                    )
                }
            }

            item("hero") {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.drawable.img_language_hero),
                        contentDescription = stringResource(R.string.cd_language_hero),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(Spacing.s16))

                    val welcome = stringResource(R.string.language_welcome)
                    Text(
                        // The design puts the "!" in the accent colour, so the headline is
                        // one string with a coloured tail rather than two Texts that would
                        // break apart at a different font scale.
                        text = buildAnnotatedString {
                            val mark = welcome.indexOfLast { it == '!' }
                            if (mark < 0) {
                                append(welcome)
                            } else {
                                append(welcome.substring(0, mark))
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                    append(welcome.substring(mark))
                                }
                            }
                        },
                        style = UwyhTheme.type.displayM,
                        color = UwyhTheme.colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(Spacing.s6))
                    Text(
                        text = stringResource(R.string.language_subtitle),
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = Spacing.s24),
                    )
                    Spacer(Modifier.height(Spacing.s16))
                }
            }

            items(AppLanguageModel.entries, key = { it.name }) { language ->
                LanguageRow(
                    language = language,
                    selected = language.languageAbbr == currentCode,
                    onClick = { onSelect(language) },
                    modifier = Modifier.padding(horizontal = Spacing.s20),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .padding(horizontal = Spacing.s20, vertical = Spacing.s12),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            UPrimaryButton(
                text = stringResource(R.string.language_continue),
                onClick = onContinue,
                trailingIcon = painterResource(UwyhIcons.ArrowRight),
            )
        }
    }
}

@Composable
private fun LanguageRow(
    language: AppLanguageModel,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = UwyhTheme.colors
    val scheme = MaterialTheme.colorScheme
    // The tile colour is the language's own slot in the ramp, so a row keeps its colour
    // wherever it is listed.
    val accent = colors.accentFor(AppLanguageModel.entries.indexOf(language))

    UCard(
        modifier = modifier.heightIn(min = 72.dp),
        border = if (selected) scheme.primary else scheme.outline,
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(Radius.r12)
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = language.badge,
                    style = UwyhTheme.type.labelS,
                    color = if (colors.isDark) Color(0xFF1B1B2B) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = language.languageDes,
                    style = UwyhTheme.type.titleS,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (language == AppLanguageModel.DEFAULT) {
                        stringResource(R.string.language_default)
                    } else {
                        language.languageName
                    },
                    style = UwyhTheme.type.bodyS,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (selected) scheme.primary else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) scheme.primary else colors.outlineStrong,
                        shape = RoundedCornerShape(percent = 50),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        painter = painterResource(UwyhIcons.Check),
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

/**
 * The privacy policy ships as text, not a WebView — a WebView would need INTERNET, which
 * the app deliberately does not have.
 */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    LegalScreen(
        title = stringResource(R.string.settings_privacy),
        body = stringResource(R.string.privacy_policy_body),
        onBack = onBack,
    )
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    LegalScreen(
        title = stringResource(R.string.settings_licenses),
        body = stringResource(R.string.licenses_body),
        onBack = onBack,
    )
}

@Composable
private fun LegalScreen(title: String, body: String, onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20),
        contentPadding = PaddingValues(bottom = Spacing.s32),
    ) {
        item("bar") {
            UTopBar(
                title = title,
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
            )
        }
        item("body") {
            Column {
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = body,
                    style = UwyhTheme.type.bodyM,
                    color = UwyhTheme.colors.textSecondary,
                )
            }
        }
    }
}
