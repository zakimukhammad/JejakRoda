package com.ezlab.jejakroda.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme

@Composable
fun JejakRodaEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(JejakRodaTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(JejakRodaTheme.colors.brandAccentSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = JejakRodaTheme.colors.onBrandAccentSubtle,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = JejakRodaTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.xs))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = JejakRodaTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.lg))
            JejakRodaPrimaryButton(text = actionText, onClick = onActionClick)
        }
    }
}

@Composable
fun JejakRodaLoadingSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 3
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(JejakRodaTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.sm)
    ) {
        repeat(itemCount) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
fun JejakRodaFullScreenLoader(
    modifier: Modifier = Modifier,
    message: String? = null
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = JejakRodaTheme.colors.brandAccent)
        if (message != null) {
            Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.md))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
    }
}

@Composable
fun JejakRodaErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(JejakRodaTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(JejakRodaTheme.colors.statusOverdueContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = JejakRodaTheme.colors.statusOverdue,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.md))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = JejakRodaTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.md))
            JejakRodaSecondaryButton(
                text = stringResource(R.string.action_retry),
                onClick = onRetry
            )
        }
    }
}

@Composable
fun JejakRodaInlineBanner(
    message: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false
) {
    val bg = if (isWarning) {
        JejakRodaTheme.colors.statusApproachingContainer
    } else {
        JejakRodaTheme.colors.statusInfoContainer
    }
    val fg = if (isWarning) {
        JejakRodaTheme.colors.statusApproaching
    } else {
        JejakRodaTheme.colors.statusInfo
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(JejakRodaTheme.spacing.sm),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = fg,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = fg
        )
    }
}
