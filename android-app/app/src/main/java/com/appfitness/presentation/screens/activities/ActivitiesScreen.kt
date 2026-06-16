package com.appfitness.presentation.screens.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appfitness.domain.model.WorkoutPlan
import com.appfitness.domain.model.groupIntoDays
import com.appfitness.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitiesScreen(
    onNavigateToDetail: (String) -> Unit,
    viewModel: WorkoutViewModel = hiltViewModel()
) {
    val plans    = viewModel.plans.collectAsState()
    val isLoading = viewModel.isLoading.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Planes de Entrenamiento", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor    = BackgroundDark,
                    titleContentColor = TextPrimary,
                )
            )
        },
        containerColor = BackgroundDark,
    ) { padding ->
        if (isLoading.value && plans.value.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentOrange)
            }
        } else {
            LazyColumn(
                modifier            = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding      = PaddingValues(vertical = 16.dp)
            ) {
                items(plans.value) { plan ->
                    WorkoutPlanCard(
                        plan    = plan,
                        onClick = { onNavigateToDetail(plan.id) }
                    )
                }
            }
        }
    }
}

private fun goalTypeLabel(goalType: String): String = when (goalType) {
    "DEFICIT"     -> "Definición"
    "SURPLUS"     -> "Volumen"
    "MAINTENANCE" -> "Mantenimiento"
    else          -> goalType
}

private fun goalColor(goalType: String) = when (goalType) {
    "DEFICIT"     -> AccentTeal
    "SURPLUS"     -> AccentOrange
    "MAINTENANCE" -> AccentGold
    else          -> AccentOrange
}

@Composable
fun WorkoutPlanCard(plan: WorkoutPlan, onClick: () -> Unit) {
    val days      = plan.exercises.groupIntoDays()
    val accentClr = goalColor(plan.goalType)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardDark)
            .clickable { onClick() }
    ) {
        // Left accent strip
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(listOf(accentClr, accentClr.copy(alpha = 0.3f)))
                )
        )

        Column(modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 18.dp)) {

            // ── Header: name + days badge
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.Top
            ) {
                Text(
                    text     = plan.name,
                    style    = MaterialTheme.typography.titleMedium,
                    color    = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentClr.copy(alpha = 0.18f)
                ) {
                    Text(
                        text     = "${days.size} día${if (days.size != 1) "s" else ""}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style    = MaterialTheme.typography.labelSmall,
                        color    = accentClr,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text  = plan.description ?: "Sin descripción",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(Modifier.height(14.dp))

            // ── Day chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                days.take(3).forEach { day ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AccentOrange.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text     = day.dayName,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style    = MaterialTheme.typography.labelSmall,
                            color    = AccentOrangeLight
                        )
                    }
                }
                if (days.size > 3) {
                    Text(
                        text     = "+${days.size - 3} más",
                        style    = MaterialTheme.typography.labelSmall,
                        color    = TextSecondary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Footer: level + goal + exercise count
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlanTag(text = plan.level,                    color = AccentGold)
                    PlanTag(text = goalTypeLabel(plan.goalType),  color = accentClr)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.DirectionsRun,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = TextSecondary
                    )
                    Text(
                        text  = "${plan.exercises.size} ejercicios",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanTag(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text     = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style    = MaterialTheme.typography.labelSmall,
            color    = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun BadgeText(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = color,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.padding(end = 4.dp)
    ) {
        Text(
            text     = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style    = MaterialTheme.typography.labelSmall
        )
    }
}
