package ge.veloair.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ge.veloair.app.data.PreferredActivity
import ge.veloair.app.data.SensitivityProfile
import ge.veloair.app.data.StationData
import ge.veloair.app.data.UserProfile
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    state: AirUiState,
    onSignIn: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onUpdatePrefs: (SensitivityProfile, PreferredActivity) -> Unit,
    onLogActivity: (String) -> Unit,
    onSelectStation: (StationData) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val profile = state.userProfile

    var nameInput by remember(profile.name) { mutableStateOf(profile.name) }
    var emailInput by remember(profile.email) { mutableStateOf(profile.email) }
    var passInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }

    val favoriteStations = remember(state.stations, profile.favoriteStationCodes) {
        state.stations.filter { it.code in profile.favoriteStationCodes }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeloColors.Background,
        contentColor = VeloColors.TextPrimary
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "პირადი კაბინეტი",
                                style = MaterialTheme.typography.headlineSmall,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = "პერსონალური პროფილი, რჩეული სადგურები და გასვლების დღიური",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "დახურვა", tint = VeloColors.TextSecondary)
                        }
                    }
                }

                // Auth / Profile Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                        border = BorderStroke(1.dp, VeloColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (profile.isSignedIn) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(VeloColors.AccentTeal.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = profile.name.take(1).uppercase().ifBlank { "U" },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = VeloColors.AccentTeal
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = VeloColors.TextPrimary
                                        )
                                        Text(
                                            text = profile.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VeloColors.TextSecondary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        border = BorderStroke(1.dp, VeloColors.Border),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("გასვლა", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            } else {
                                Text(
                                    text = "ავტორიზაცია / პროფილის შექმნა",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VeloColors.TextPrimary
                                )
                                Text(
                                    text = "პროფილი ინახავს თქვენს ჯანმრთელობის მგრძნობელობას, რჩეულ უბნებს და ველო/სეირნობის დღიურს.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VeloColors.TextSecondary
                                )
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it; authError = null },
                                    label = { Text("სახელი") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VeloColors.AccentTeal,
                                        unfocusedBorderColor = VeloColors.Border,
                                        focusedTextColor = VeloColors.TextPrimary,
                                        unfocusedTextColor = VeloColors.TextPrimary
                                    )
                                )
                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it; authError = null },
                                    label = { Text("ელ-ფოსტა") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VeloColors.AccentTeal,
                                        unfocusedBorderColor = VeloColors.Border,
                                        focusedTextColor = VeloColors.TextPrimary,
                                        unfocusedTextColor = VeloColors.TextPrimary
                                    )
                                )
                                OutlinedTextField(
                                    value = passInput,
                                    onValueChange = { passInput = it; authError = null },
                                    label = { Text("პაროლი (მინ. 4 სიმბოლო)") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VeloColors.AccentTeal,
                                        unfocusedBorderColor = VeloColors.Border,
                                        focusedTextColor = VeloColors.TextPrimary,
                                        unfocusedTextColor = VeloColors.TextPrimary
                                    )
                                )
                                if (authError != null) {
                                    Text(
                                        text = authError!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = androidx.compose.ui.graphics.Color(0xFFFA504F)
                                    )
                                }
                                Button(
                                    onClick = {
                                        when {
                                            nameInput.trim().length < 2 -> authError = "შეიყვანეთ სახელი"
                                            !emailInput.contains("@") -> authError = "შეიყვანეთ სწორი ელ-ფოსტა"
                                            passInput.length < 4 -> authError = "პაროლი უნდა იყოს მინიმუმ 4 სიმბოლო"
                                            else -> {
                                                onSignIn(nameInput, emailInput)
                                                passInput = ""
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VeloColors.AccentTeal,
                                        contentColor = VeloColors.Background
                                    )
                                ) {
                                    Text("შესვლა / შენახვა", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Personalization Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                        border = BorderStroke(1.dp, VeloColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "პერსონალური პარამეტრები",
                                style = MaterialTheme.typography.titleSmall,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = "მგრძნობელობის დონე (აისახება რეკომენდაციებზე):",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SensitivityProfile.entries.forEach { s ->
                                    val sel = profile.sensitivity == s
                                    FilterChip(
                                        selected = sel,
                                        onClick = { onUpdatePrefs(s, profile.preferredActivity) },
                                        label = { Text(s.labelKa, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                                            selectedLabelColor = VeloColors.AccentTeal,
                                            containerColor = VeloColors.SurfaceElevated,
                                            labelColor = VeloColors.TextSecondary
                                        )
                                    )
                                }
                            }
                            Text(
                                text = profile.sensitivity.descKa,
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextMuted
                            )

                            HorizontalDivider(color = VeloColors.Border)

                            Text(
                                text = "ძირითადი აქტივობა:",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PreferredActivity.entries.forEach { a ->
                                    val sel = profile.preferredActivity == a
                                    FilterChip(
                                        selected = sel,
                                        onClick = { onUpdatePrefs(profile.sensitivity, a) },
                                        label = { Text(a.labelKa, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                                            selectedLabelColor = VeloColors.AccentTeal,
                                            containerColor = VeloColors.SurfaceElevated,
                                            labelColor = VeloColors.TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Activity Logger (Ride / Walk Diary)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                        border = BorderStroke(1.dp, VeloColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "გასვლების დღიური (${profile.activityLogs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = VeloColors.TextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onLogActivity("ველო-გასვლა") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                                        contentColor = VeloColors.AccentTeal
                                    )
                                ) {
                                    Icon(Icons.Rounded.DirectionsBike, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+ ველო", style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = { onLogActivity("ფეხით სეირნობა") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VeloColors.AccentGreen.copy(alpha = 0.22f),
                                        contentColor = VeloColors.AccentTeal
                                    )
                                ) {
                                    Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+ სეირნობა", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            if (profile.activityLogs.isEmpty()) {
                                Text(
                                    text = "დააფიქსირეთ თქვენი ველო-გასვლა ან სეირნობა — აპლიკაცია შეინახავს დროს, ქალაქს, ჰაერის ქულას და ტემპერატურას.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VeloColors.TextMuted
                                )
                            } else {
                                profile.activityLogs.take(5).forEach { log ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = VeloColors.SurfaceElevated,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "${log.typeKa} • ${log.cityKa}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = VeloColors.TextPrimary
                                                )
                                                Text(
                                                    text = log.timestampKa,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = VeloColors.TextMuted
                                                )
                                            }
                                            Text(
                                                text = "ქულა: ${log.score}" + (log.tempC?.let { " • ${String.format("%.0f", it)}°C" } ?: ""),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = VeloColors.AccentTeal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Favorite Stations
                if (favoriteStations.isNotEmpty()) {
                    item {
                        Text(
                            text = "რჩეული სადგურები (★)",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                    items(favoriteStations, key = { it.code }) { st ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VeloColors.Surface,
                            border = BorderStroke(1.dp, VeloColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectStation(st)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.Color(0xFFF0E641),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.displayName(), style = MaterialTheme.typography.labelLarge, color = VeloColors.TextPrimary)
                                    Text("${st.cityKa} • ${st.overallLevel.labelKa}", style = MaterialTheme.typography.labelSmall, color = st.overallLevel.color)
                                }
                                Text("${st.cycling.score}/100", style = MaterialTheme.typography.labelLarge, color = st.overallLevel.color)
                            }
                        }
                    }
                }
            }
        }
    }
}
