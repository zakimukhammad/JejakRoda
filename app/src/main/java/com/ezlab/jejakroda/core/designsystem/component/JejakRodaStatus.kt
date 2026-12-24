package com.ezlab.jejakroda.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.MaintenanceStatus

@Composable
fun MaintenanceStatusBadge(
    status: MaintenanceStatus,
    modifier: Modifier = Modifier
) {
    val colors = JejakRodaTheme.colors
    val (labelRes, icon, fg, bg) = when (status) {
        MaintenanceStatus.NORMAL -> Quad(
            R.string.status_normal,
            Icons.Rounded.CheckCircle,
            colors.statusNormal,
            colors.statusNormalContainer
        )
        MaintenanceStatus.APPROACHING -> Quad(
            R.string.status_approaching,
            Icons.Rounded.Schedule,
            colors.statusApproaching,
            colors.statusApproachingContainer
        )
        MaintenanceStatus.DUE -> Quad(
            R.string.status_due,
            Icons.Rounded.NotificationsActive,
            colors.statusDue,
            colors.statusDueContainer
        )
        MaintenanceStatus.OVERDUE -> Quad(
            R.string.status_overdue,
            Icons.Rounded.Warning,
            colors.statusOverdue,
            colors.statusOverdueContainer
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

@Composable
fun MaintenanceProgressBar(
    progress: Float,
    status: MaintenanceStatus,
    modifier: Modifier = Modifier
) {
    val colors = JejakRodaTheme.colors
    val indicatorColor = when (status) {
        MaintenanceStatus.NORMAL -> colors.statusNormal
        MaintenanceStatus.APPROACHING -> colors.statusApproaching
        MaintenanceStatus.DUE -> colors.statusDue
        MaintenanceStatus.OVERDUE -> colors.statusOverdue
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50)),
        color = indicatorColor,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round
    )
}

private data class Quad(
    val labelRes: Int,
    val icon: ImageVector,
    val fg: Color,
    val bg: Color
)
