package ge.veloair.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.GeorgianCities
import ge.veloair.app.data.StationData
import ge.veloair.app.ui.theme.VeloColors

private data class CityPickerItem(
    val nameKa: String,
    val regionKa: String,
    val detectorCount: Int,
    val level: AqiLevel,
    val score: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerSheet(
    selectedCity: String,
    stations: List<StationData>,
    onSelectCity: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val itemsList = remember(stations) {
        val officialByCity = stations.groupBy { it.cityKa }
        val knownNames = linkedSetOf<String>()
        val result = mutableListOf<CityPickerItem>()

        // 1. All official air.gov.ge detector cities first (Tbilisi first)
        val sortedOfficialCities = officialByCity.keys.sortedWith(
            compareBy<String> { if (it == "თბილისი") 0 else 1 }.thenBy { it }
        )
        for (cityName in sortedOfficialCities) {
            knownNames.add(cityName)
            val sts = officialByCity[cityName].orEmpty()
            val best = sts.maxByOrNull { it.cycling.score }
            val reg = GeorgianCities.findByName(cityName)?.regionKa ?: "საქართველო"
            result.add(
                CityPickerItem(
                    nameKa = cityName,
                    regionKa = reg,
                    detectorCount = sts.size,
                    level = best?.overallLevel ?: AqiLevel.NO_DATA,
                    score = best?.cycling?.score ?: 0
                )
            )
        }

        // 2. All other Georgian cities & resorts (interpolated via nearest detector)
        for (gCity in GeorgianCities.all) {
            if (knownNames.contains(gCity.nameKa)) continue
            knownNames.add(gCity.nameKa)
            val syn = GeorgianCities.buildSyntheticStationForCity(gCity, stations)
            result.add(
                CityPickerItem(
                    nameKa = gCity.nameKa,
                    regionKa = gCity.regionKa,
                    detectorCount = 0,
                    level = syn?.overallLevel ?: AqiLevel.NO_DATA,
                    score = syn?.cycling?.score ?: 0
                )
            )
        }
        result
    }

    val filtered = remember(itemsList, query) {
        if (query.isBlank()) itemsList
        else {
            val q = query.trim().lowercase()
            itemsList.filter {
                it.nameKa.lowercase().contains(q) || it.regionKa.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeloColors.Background,
        contentColor = VeloColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "აირჩიე ქალაქი",
                        style = MaterialTheme.typography.headlineSmall,
                        color = VeloColors.TextPrimary
                    )
                    Text(
                        text = "საქართველოს ყველა ქალაქი — ოფიციალური და უახლოესი დეტექტორებით",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "დახურვა", tint = VeloColors.TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "მოძებნე ქალაქი ან რეგიონი (მაგ: ბათუმი, ქუთაისი, თელავი)...",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextMuted
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = VeloColors.AccentTeal)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VeloColors.Surface,
                    unfocusedContainerColor = VeloColors.Surface,
                    focusedBorderColor = VeloColors.AccentTeal,
                    unfocusedBorderColor = VeloColors.Border,
                    focusedTextColor = VeloColors.TextPrimary,
                    unfocusedTextColor = VeloColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.nameKa }) { item ->
                    val isSelected = item.nameKa == selectedCity
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) VeloColors.AccentTeal.copy(alpha = 0.16f) else VeloColors.Surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) VeloColors.AccentTeal else VeloColors.Border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCity(item.nameKa)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(item.level.color)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.nameKa,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VeloColors.TextPrimary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.regionKa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.TextMuted
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (item.detectorCount > 0) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sensors,
                                            contentDescription = null,
                                            tint = VeloColors.AccentTeal,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${item.detectorCount} ოფიც. დეტექტორი",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.AccentTeal
                                        )
                                    } else {
                                        Text(
                                            text = "შეფასება უახლოესი დეტექტორით (~)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextSecondary
                                        )
                                    }
                                }
                            }
                            if (item.score > 0) {
                                Text(
                                    text = if (item.detectorCount > 0) "${item.score}" else "~${item.score}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = item.level.color
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = VeloColors.AccentTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
