package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CarCategory
import com.example.data.CarCustomization
import com.example.data.CarUpgrades
import com.example.data.ColorOption
import com.example.data.GameCatalog
import com.example.data.PartOption
import com.example.data.PlayerProgress
import com.example.data.UpgradeSpec
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitGlass
import com.example.ui.theme.CockpitSurfaceHigh
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

@Composable
fun GarageOverlay(
    progress: PlayerProgress,
    previewCarId: String,
    insufficientCoins: Boolean,
    onDragOrbit: (Float, Float) -> Unit,
    onSelectPreviewCar: (String) -> Unit,
    onBuyOrEquip: (String) -> Unit,
    onBuyUpgrade: (String) -> Unit,
    onSelectPaint: (String) -> Unit,
    onUpdateCustomization: (CarCustomization) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = LOJA (24), 1 = MELHORIAS, 2 = TUNING (18)
    var selectedCategory by remember { mutableStateOf(CarCategory.ALL) }

    val car = GameCatalog.carById(previewCarId)
    val isUnlocked = car.id in progress.unlockedCarIds
    val isEquipped = progress.selectedCarId == car.id
    val custom = progress.customization
    val upgrades = progress.upgrades
    val interiorStyle = GameCatalog.interiorStyleById(custom.interiorStyleId)
    val interiorAccent = Color(interiorStyle.r, interiorStyle.g, interiorStyle.b)

    val filteredCars = remember(selectedCategory) {
        if (selectedCategory == CarCategory.ALL) GameCatalog.cars
        else GameCatalog.cars.filter { it.category == selectedCategory }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen left drag gesture region so user can spin the 3D car in 360°!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDragOrbit(-dragAmount.x * 0.008f, dragAmount.y * 0.004f)
                    }
                }
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Left area: floating header & orbit hint over the open 3D car showcase
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = CockpitGlass,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("garage_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = TextPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "${stringResource(R.string.btn_shop)} (${GameCatalog.cars.size})",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                            color = TextPrimary
                        )
                        Text(
                            text = "${car.name} • ${car.category.label}",
                            color = NitroCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(15.dp))
                            Text(progress.coins.toString(), style = MaterialTheme.typography.titleMedium, color = TrophyGold)
                        }
                    }
                }

                // Bottom hint chip + live stats pill reflecting upgrades
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val upgradedSpeed = (car.speedRating * upgrades.engineSpeedMult).coerceAtMost(1f)
                    val upgradedAccel = (car.accelRating * upgrades.engineAccelMult).coerceAtMost(1f)
                    val upgradedHandling = (car.handlingRating * upgrades.tireHandlingMult).coerceAtMost(1f)
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (upgrades.totalLevels > 0) interiorAccent.copy(alpha = 0.55f) else CockpitBorder),
                        modifier = Modifier.width(232.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (upgrades.totalLevels > 0) {
                                Text(
                                    text = "OFICINA NV ${upgrades.totalLevels}/30",
                                    color = TrophyGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                )
                            }
                            CarStatBar(stringResource(R.string.label_speed), upgradedSpeed, RacingOrange)
                            CarStatBar(stringResource(R.string.label_accel), upgradedAccel, NitroCyan)
                            CarStatBar(stringResource(R.string.label_handling), upgradedHandling, SignalGreen)
                        }
                    }
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.RotateRight, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(15.dp))
                            Text(stringResource(R.string.hint_drag_orbit), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Text(
                        text = stringResource(R.string.credits_3d_models),
                        color = TextSecondary.copy(alpha = 0.72f),
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right side cockpit panel: Switch between 24 Cars and 18 Customizations
            Surface(
                color = CockpitGlass,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CockpitBorder),
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Mode Tabs: LOJA (24) / MELHORIAS / TUNING (18)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShopTabPill(
                            label = "LOJA (${GameCatalog.cars.size})",
                            icon = Icons.Default.Storefront,
                            active = selectedTab == 0,
                            activeBg = RacingOrange,
                            activeFg = TextPrimary,
                            tag = "garage_tab_cars",
                            modifier = Modifier.weight(1f),
                            onClick = { selectedTab = 0 }
                        )
                        ShopTabPill(
                            label = stringResource(R.string.label_upgrades),
                            icon = Icons.Default.Upgrade,
                            active = selectedTab == 1,
                            activeBg = TrophyGold,
                            activeFg = Color(0xFF0B0F17),
                            tag = "garage_tab_upgrades",
                            modifier = Modifier.weight(1f),
                            onClick = { selectedTab = 1 }
                        )
                        ShopTabPill(
                            label = "TUNING",
                            icon = Icons.Default.Build,
                            active = selectedTab == 2,
                            activeBg = NitroCyan,
                            activeFg = Color(0xFF06131C),
                            tag = "garage_tab_tuning",
                            modifier = Modifier.weight(0.88f),
                            onClick = { selectedTab = 2 }
                        )
                    }

                    if (selectedTab == 0) {
                        // Category filter chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CarCategory.entries.forEach { cat ->
                                val active = selectedCategory == cat
                                Surface(
                                    onClick = { selectedCategory = cat },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) NitroCyan.copy(alpha = 0.28f) else CockpitSurfaceHigh,
                                    border = BorderStroke(1.dp, if (active) NitroCyan else CockpitBorder)
                                ) {
                                    Text(
                                        text = cat.label,
                                        color = if (active) NitroCyan else TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        // Scrollable 24-car catalog
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filteredCars.forEach { item ->
                                val selected = item.id == previewCarId
                                val owned = item.id in progress.unlockedCarIds
                                Surface(
                                    onClick = { onSelectPreviewCar(item.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) RacingOrange.copy(alpha = 0.26f) else CockpitSurfaceHigh,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) RacingOrange else CockpitBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("garage_car_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                if (!owned) {
                                                    Icon(Icons.Default.Lock, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(13.dp))
                                                }
                                                Text(
                                                    text = item.name,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${item.category.label} • ${item.tagline}",
                                                color = TextSecondary,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = when {
                                                item.id == progress.selectedCarId -> "USO"
                                                owned -> "SEU"
                                                else -> "${item.price}"
                                            },
                                            color = when {
                                                item.id == progress.selectedCarId -> SignalGreen
                                                owned -> NitroCyan
                                                else -> TrophyGold
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (selectedTab == 1) {
                        // Scrollable upgrades (Pneu, Areia, Pó, Motor, Turbo, Freios) + Stylish Interior Accent
                        UpgradesTabContent(
                            coins = progress.coins,
                            upgrades = upgrades,
                            custom = custom,
                            interiorStyle = interiorStyle,
                            interiorAccent = interiorAccent,
                            insufficientCoins = insufficientCoins,
                            onBuyUpgrade = onBuyUpgrade,
                            onSelectInteriorStyle = { styleId ->
                                onUpdateCustomization(custom.copy(interiorStyleId = styleId))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        // Scrollable 18 live 3D customization sections!
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. Paint colors
                            CustomSectionLabel("1. PINTURA (${GameCatalog.paints.size})")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GameCatalog.paints.forEach { paint ->
                                    val selected = progress.selectedPaintId == paint.id
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(paint.r, paint.g, paint.b))
                                            .border(
                                                if (selected) 2.5.dp else 1.dp,
                                                if (selected) TextPrimary else Color.White.copy(alpha = 0.25f),
                                                CircleShape
                                            )
                                            .clickable { onSelectPaint(paint.id) }
                                            .testTag("paint_${paint.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = paint.name,
                                                tint = if (paint.id == "pearl" || paint.id == "gold") Color.Black else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Finish
                            PartChipSection("2. ACABAMENTO", custom.finishId, GameCatalog.finishes.map { PartOption(it.id, it.name) }) {
                                onUpdateCustomization(custom.copy(finishId = it))
                            }
                            // 3. Body Kit
                            PartChipSection("3. BODY KIT", custom.bodyKitId, GameCatalog.bodyKits) {
                                onUpdateCustomization(custom.copy(bodyKitId = it))
                            }
                            // 4. Hood
                            PartChipSection("4. CAPÔ", custom.hoodId, GameCatalog.hoods) {
                                onUpdateCustomization(custom.copy(hoodId = it))
                            }
                            // 5. Roof
                            PartChipSection("5. TETO", custom.roofId, GameCatalog.roofs) {
                                onUpdateCustomization(custom.copy(roofId = it))
                            }
                            // 6. Spoiler
                            PartChipSection("6. AEROFÓLIO", custom.spoilerId, GameCatalog.spoilers) {
                                onUpdateCustomization(custom.copy(spoilerId = it))
                            }
                            // 7. Livery
                            PartChipSection("7. PINTURA DE CORRIDA", custom.liveryId, GameCatalog.liveries) {
                                onUpdateCustomization(custom.copy(liveryId = it))
                            }
                            // 8. Exhaust
                            PartChipSection("8. ESCAPAMENTO", custom.exhaustId, GameCatalog.exhausts) {
                                onUpdateCustomization(custom.copy(exhaustId = it))
                            }
                            // 9. Stance
                            PartChipSection("9. ALTURA / STANCE", custom.stanceId, GameCatalog.stances) {
                                onUpdateCustomization(custom.copy(stanceId = it))
                            }
                            // 10. Camber
                            PartChipSection("10. CAMBAGEM", custom.camberId, GameCatalog.cambers) {
                                onUpdateCustomization(custom.copy(camberId = it))
                            }
                            // 11. Wheel Style
                            PartChipSection("11. MODELO DE RODA", custom.wheelStyleId, GameCatalog.wheelStyles) {
                                onUpdateCustomization(custom.copy(wheelStyleId = it))
                            }
                            // 12. Rim Color
                            ColorChipSection("12. COR DO ARO", custom.rimId, GameCatalog.rims) {
                                onUpdateCustomization(custom.copy(rimId = it))
                            }
                            // 13. Brake Caliper
                            ColorChipSection("13. PINÇA DE FREIO", custom.caliperId, GameCatalog.calipers) {
                                onUpdateCustomization(custom.copy(caliperId = it))
                            }
                            // 14. Window Tint
                            ColorChipSection("14. INSULFILM", custom.tintId, GameCatalog.tints) {
                                onUpdateCustomization(custom.copy(tintId = it))
                            }
                            // 15. Headlights
                            ColorChipSection("15. FARÓIS", custom.headlightId, GameCatalog.headlights) {
                                onUpdateCustomization(custom.copy(headlightId = it))
                            }
                            // 16. Underglow Neon
                            ColorChipSection("16. NEON INFERIOR", custom.underglowId, GameCatalog.underglows) {
                                onUpdateCustomization(custom.copy(underglowId = it))
                            }
                            // 17. Nitro Flame
                            ColorChipSection("17. CHAMA DO NITRO", custom.nitroFlameId, GameCatalog.nitroFlames) {
                                onUpdateCustomization(custom.copy(nitroFlameId = it))
                            }
                            // 18. Drift Smoke
                            ColorChipSection("18. FUMAÇA DE DRIFT", custom.smokeId, GameCatalog.smokeColors) {
                                onUpdateCustomization(custom.copy(smokeId = it))
                            }
                        }
                    }

                    // Bottom Buy / Equip Action (shown on LOJA & TUNING tabs; Upgrades tab has per-item buy buttons)
                    if (selectedTab != 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (insufficientCoins && !isUnlocked) {
                                Text(
                                    text = "Moedas insuficientes — vença corridas em 1º lugar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrakeRed
                                )
                            }
                            Button(
                                onClick = { onBuyOrEquip(car.id) },
                                enabled = !isEquipped,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        isEquipped -> SignalGreen.copy(alpha = 0.25f)
                                        isUnlocked -> RacingOrange
                                        else -> TrophyGold
                                    },
                                    contentColor = if (!isUnlocked) Color(0xFF0B0F17) else TextPrimary,
                                    disabledContainerColor = SignalGreen.copy(alpha = 0.22f),
                                    disabledContentColor = SignalGreen
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("garage_action_button")
                            ) {
                                Text(
                                    text = when {
                                        isEquipped -> stringResource(R.string.btn_equipped)
                                        isUnlocked -> stringResource(R.string.btn_equip)
                                        else -> "${stringResource(R.string.btn_buy)} • ${car.price}"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomSectionLabel(title: String) {
    Text(
        text = title,
        color = TextSecondary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun PartChipSection(
    title: String,
    selectedId: String,
    options: List<PartOption>,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CustomSectionLabel(title)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { opt ->
                val active = opt.id == selectedId
                Surface(
                    onClick = { onSelect(opt.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) RacingOrange.copy(alpha = 0.28f) else CockpitSurfaceHigh,
                    border = BorderStroke(1.dp, if (active) RacingOrange else CockpitBorder)
                ) {
                    Text(
                        text = opt.name,
                        color = if (active) TextPrimary else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorChipSection(
    title: String,
    selectedId: String,
    options: List<ColorOption>,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CustomSectionLabel(title)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { opt ->
                val active = opt.id == selectedId
                Surface(
                    onClick = { onSelect(opt.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) NitroCyan.copy(alpha = 0.22f) else CockpitSurfaceHigh,
                    border = BorderStroke(1.dp, if (active) NitroCyan else CockpitBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (opt.id == "none") Color.DarkGray
                                    else Color(opt.r, opt.g, opt.b)
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        )
                        Text(
                            text = opt.name,
                            color = if (active) TextPrimary else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeBg: Color,
    activeFg: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) activeBg else CockpitSurfaceHigh,
        modifier = modifier
            .height(48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeFg else TextPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                color = if (active) activeFg else TextPrimary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UpgradesTabContent(
    coins: Int,
    upgrades: CarUpgrades,
    custom: CarCustomization,
    interiorStyle: ColorOption,
    interiorAccent: Color,
    insufficientCoins: Boolean,
    onBuyUpgrade: (String) -> Unit,
    onSelectInteriorStyle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (insufficientCoins) {
            Surface(
                color = BrakeRed.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BrakeRed.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Moedas insuficientes — vença corridas em 1º lugar",
                    color = BrakeRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        GameCatalog.upgrades.forEach { spec ->
            UpgradeCard(
                spec = spec,
                level = upgrades.levelOf(spec.id),
                coins = coins,
                onBuy = { onBuyUpgrade(spec.id) }
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        InteriorStylePreviewCard(
            selectedId = custom.interiorStyleId,
            styleOption = interiorStyle,
            accentColor = interiorAccent,
            onSelect = onSelectInteriorStyle
        )
    }
}

@Composable
private fun UpgradeCard(
    spec: UpgradeSpec,
    level: Int,
    coins: Int,
    onBuy: () -> Unit
) {
    val nextCost = spec.costForNextLevel(level)
    val isMax = nextCost == null
    val canAfford = nextCost != null && coins >= nextCost

    val (icon, tint) = when (spec.id) {
        "tire" -> Icons.Default.TireRepair to SignalGreen
        "sand" -> Icons.Default.Terrain to TrophyGold
        "dust" -> Icons.Default.Grain to Color(0xFFDFB07C)
        "engine" -> Icons.Default.Speed to RacingOrange
        "turbo" -> Icons.Default.Bolt to NitroCyan
        "brake" -> Icons.Default.StopCircle to BrakeRed
        else -> Icons.Default.Tune to NitroCyan
    }

    Surface(
        color = CockpitSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (level > 0) tint.copy(alpha = 0.45f) else CockpitBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upgrade_card_${spec.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f))
                    .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = spec.name, tint = tint, modifier = Modifier.size(19.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = spec.name.uppercase(),
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "NV $level/${spec.maxLevel}",
                        color = tint,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = spec.subtitle,
                    color = TextSecondary,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (seg in 1..spec.maxLevel) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (seg <= level) tint else Color(0xFF232D42))
                        )
                    }
                }
                Text(
                    text = spec.bonusLabel,
                    color = tint.copy(alpha = 0.85f),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                onClick = onBuy,
                enabled = !isMax,
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isMax -> SignalGreen.copy(alpha = 0.18f)
                    canAfford -> TrophyGold
                    else -> Color(0xFF252D3F)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        isMax -> SignalGreen.copy(alpha = 0.55f)
                        canAfford -> TrophyGold
                        else -> CockpitBorder
                    }
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("upgrade_buy_${spec.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (isMax) {
                        Icon(Icons.Default.Check, contentDescription = "Máximo", tint = SignalGreen, modifier = Modifier.size(14.dp))
                        Text("MÁX", color = SignalGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    } else {
                        Icon(
                            Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = if (canAfford) Color(0xFF0B0F17) else TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = nextCost.toString(),
                            color = if (canAfford) Color(0xFF0B0F17) else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteriorStylePreviewCard(
    selectedId: String,
    styleOption: ColorOption,
    accentColor: Color,
    onSelect: (String) -> Unit
) {
    Surface(
        color = CockpitSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.label_interior_style),
                        color = TextPrimary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                }
                Text(
                    text = styleOption.name,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Sleek interior finish strip preview (same dashboard layout, stylish trim color)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0B0F17))
                    .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .border(2.dp, accentColor, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor.copy(alpha = 0.8f))
                    )
                    Text("KM/H", color = accentColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }

            Text(
                text = "Mesmo painel, acabamento estiloso no velocímetro.",
                color = TextSecondary,
                fontSize = 9.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameCatalog.interiorStyles.forEach { opt ->
                    val active = opt.id == selectedId
                    val chipColor = Color(opt.r, opt.g, opt.b)
                    Surface(
                        onClick = { onSelect(opt.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) chipColor.copy(alpha = 0.22f) else Color(0xFF141B2B),
                        border = BorderStroke(1.dp, if (active) chipColor else CockpitBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("interior_${opt.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(chipColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            )
                            Text(
                                text = opt.name,
                                color = if (active) TextPrimary else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarStatBar(label: String, value: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
            Text(text = "${(value * 100).toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF232D42))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}
