package com.appfitness.presentation.screens.dashboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import com.appfitness.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToActivities: () -> Unit,
    onNavigateToNutrition:  () -> Unit,
    onNavigateToTracking:   () -> Unit,
    onNavigateToCheckIn:    () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val healthState by viewModel.healthState.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { viewModel.refreshHealthData() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = AccentOrange)) { append("APP") }
                            withStyle(SpanStyle(color = TextPrimary)) { append("FITNESS") }
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundDark,
                    titleContentColor = TextPrimary,
                ),
            )
        },
        containerColor = BackgroundDark,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Hero banner ─────────────────────────────────────────────────
            HeroBanner(modifier = Modifier.padding(horizontal = 16.dp))

            // ── Health Connect stats ─────────────────────────────────────────
            if (healthState.available) {
                HealthStatsRow(
                    healthState       = healthState,
                    onRequestPermission = {
                        permissionLauncher.launch(viewModel.healthConnectManager.permissions)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // ── Quick actions grid ───────────────────────────────────────────
            Text(
                text     = "Módulos",
                style    = MaterialTheme.typography.titleMedium,
                color    = TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Column(
                modifier            = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(
                        modifier    = Modifier.weight(1f),
                        icon        = Icons.AutoMirrored.Filled.DirectionsRun,
                        iconColor   = AccentOrange,
                        title       = "Entrenos",
                        subtitle    = "Mis planes",
                        onClick     = onNavigateToActivities
                    )
                    QuickActionCard(
                        modifier    = Modifier.weight(1f),
                        icon        = Icons.Default.Restaurant,
                        iconColor   = AccentTeal,
                        title       = "Nutrición",
                        subtitle    = "Plan diario",
                        onClick     = onNavigateToNutrition
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(
                        modifier    = Modifier.weight(1f),
                        icon        = Icons.Default.TrendingUp,
                        iconColor   = AccentGold,
                        title       = "Evolución",
                        subtitle    = "Fotos + IA",
                        onClick     = onNavigateToTracking
                    )
                    QuickActionCard(
                        modifier    = Modifier.weight(1f),
                        icon        = Icons.Default.CheckCircle,
                        iconColor   = Color(0xFF9B59B6),
                        title       = "Check-In",
                        subtitle    = "Revisión quincenal",
                        onClick     = onNavigateToCheckIn
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HeroBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AccentOrangeDim, CardDark),
                    start  = Offset(0f, 0f),
                    end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .padding(24.dp)
    ) {
        // Accent strip on the left
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(AccentOrange)
                .align(Alignment.CenterStart)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text          = "ENTRENA HOY",
                style         = MaterialTheme.typography.labelLarge,
                color         = AccentOrange,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text      = "Cada repetición cuenta.",
                style     = MaterialTheme.typography.headlineMedium,
                color     = TextPrimary,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text  = "El progreso llega con consistencia.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        // Decorative icon
        Icon(
            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
            contentDescription = null,
            modifier = Modifier
                .size(72.dp)
                .align(Alignment.BottomEnd),
            tint = AccentOrange.copy(alpha = 0.15f)
        )
    }
}

@Composable
private fun HealthStatsRow(
    healthState:          HealthUiState,
    onRequestPermission:  () -> Unit,
    modifier:             Modifier = Modifier
) {
    Row(
        modifier            = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!healthState.permissionsGranted) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onRequestPermission() },
                color   = CardDark,
                shape   = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier            = Modifier.padding(16.dp),
                    verticalAlignment   = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FavoriteBorder, null, tint = AccentTeal, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Conectar Health Connect", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    Text("Conectar", style = MaterialTheme.typography.labelMedium, color = AccentOrange)
                }
            }
        } else {
            StatChip(
                modifier = Modifier.weight(1f),
                icon     = Icons.Default.DirectionsWalk,
                label    = "Pasos hoy",
                value    = healthState.todaySteps?.let { "%,d".format(it) } ?: "—",
                color    = AccentTeal
            )
            StatChip(
                modifier = Modifier.weight(1f),
                icon     = Icons.Default.MonitorWeight,
                label    = "Último peso",
                value    = healthState.latestWeightKg?.let { "%.1f kg".format(it) } ?: "—",
                color    = AccentGold
            )
        }
    }
}

@Composable
private fun StatChip(
    icon:     ImageVector,
    label:    String,
    value:    String,
    color:    Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color    = CardDark,
        shape    = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun QuickActionCard(
    icon:      ImageVector,
    iconColor: Color,
    title:     String,
    subtitle:  String,
    onClick:   () -> Unit,
    modifier:  Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clickable { onClick() },
        color  = CardDark,
        shape  = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier            = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Icon badge
            Box(
                modifier          = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.18f)),
                contentAlignment  = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }

            Column {
                Text(title,    style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,  color = TextSecondary)
            }
        }
    }
}
