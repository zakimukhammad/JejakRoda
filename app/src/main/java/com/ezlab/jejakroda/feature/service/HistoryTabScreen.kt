package com.ezlab.jejakroda.feature.service

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.feature.expense.ExpenseScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryTabScreen(
    onAddServiceClick: (String?) -> Unit,
    onServiceClick: (String) -> Unit,
    onOpenFuelLog: (String) -> Unit = {},
    onOpenReportClick: () -> Unit = {},
    onAddVehicleClick: () -> Unit
) {
    var selectedSegment by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_history),
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                actions = {
                    IconButton(onClick = onOpenReportClick) {
                        Icon(
                            imageVector = Icons.Rounded.Assessment,
                            contentDescription = "Laporan & Statistik"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Segmented Control: Riwayat Servis | Pengeluaran
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = JejakRodaTheme.spacing.md, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, JejakRodaTheme.colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Riwayat Servis", "Pengeluaran").forEachIndexed { idx, label ->
                        val active = selectedSegment == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) JejakRodaTheme.colors.brandAccentSubtle else Color.Transparent
                                )
                                .clickable { selectedSegment = idx }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) {
                                    JejakRodaTheme.colors.onBrandAccentSubtle
                                } else {
                                    JejakRodaTheme.colors.textSecondary
                                }
                            )
                        }
                    }
                }
            }

            if (selectedSegment == 0) {
                ServiceHistoryScreen(
                    initialVehicleId = null,
                    showBackButton = false,
                    showTopBar = false,
                    onAddServiceClick = onAddServiceClick,
                    onServiceClick = onServiceClick
                )
            } else {
                ExpenseScreen(
                    initialVehicleId = null,
                    showTopBar = false,
                    onOpenServiceDetail = onServiceClick,
                    onOpenFuelLog = onOpenFuelLog,
                    onAddVehicleClick = onAddVehicleClick
                )
            }
        }
    }
}
