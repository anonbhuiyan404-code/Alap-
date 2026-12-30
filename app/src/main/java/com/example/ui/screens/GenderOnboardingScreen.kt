package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CompanionAction
import com.example.data.model.CompanionType
import com.example.data.model.UserGender
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowIconBadge
import com.example.ui.components.NeonWaveBackdrop
import com.example.ui.components.SwirlingVoiceOrb
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SoftMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GenderOnboardingScreen(
    onGenderSelected: (UserGender) -> Unit
) {
    var selectedGender by remember { mutableStateOf(UserGender.MALE) }
    val previewCompanion = selectedGender.initialCompanion()

    NeonWaveBackdrop(
        glowColor = if (previewCompanion == CompanionType.MAYA) SoftMagenta else NeonCyan,
        glowSecondary = ElectricViolet
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                SwirlingVoiceOrb(
                    action = CompanionAction.WAVE,
                    companion = previewCompanion,
                    size = 168.dp
                )

                Text(
                    text = "${previewCompanion.displayName} • ${previewCompanion.bnName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonCyan
                )

                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                GenderChoiceCard(
                    label = stringResource(R.string.gender_male),
                    matchText = stringResource(R.string.gender_male_match),
                    icon = Icons.Rounded.Face,
                    selected = selectedGender == UserGender.MALE,
                    accentColor = SoftMagenta,
                    tag = "gender_male_card",
                    onClick = { selectedGender = UserGender.MALE }
                )

                GenderChoiceCard(
                    label = stringResource(R.string.gender_female),
                    matchText = stringResource(R.string.gender_female_match),
                    icon = Icons.Rounded.Face3,
                    selected = selectedGender == UserGender.FEMALE,
                    accentColor = NeonCyan,
                    tag = "gender_female_card",
                    onClick = { selectedGender = UserGender.FEMALE }
                )

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = { onGenderSelected(selectedGender) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_continue_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricViolet,
                        contentColor = TextPrimary
                    ),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.6f), SoftMagenta.copy(alpha = 0.6f)))
                    )
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = "  ${stringResource(R.string.onboarding_continue)} with ${previewCompanion.displayName}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun GenderChoiceCard(
    label: String,
    matchText: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        if (selected) accentColor.copy(alpha = 0.8f) else GlassBorder,
        label = "gender_border"
    )
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        cornerRadius = 22.dp,
        fillColor = if (selected) GlassFillStrong else GlassFill,
        borderColor = borderColor,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlowIconBadge(
                icon = icon,
                contentDescription = null,
                accentStart = accentColor,
                accentEnd = if (selected) ElectricViolet else IndigoPulse,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleMedium)
                Text(text = matchText, style = MaterialTheme.typography.bodyMedium, color = accentColor.copy(alpha = 0.9f))
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
