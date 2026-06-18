package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.*
import kotlin.math.*

// Premium Theme Colors
val SpaceDark = Color(0xFF0C0721)
val SpaceCardBg = Color(0xFF161138)
val AccentNeonCyan = Color(0xFF00E5FF)
val AccentNeonGreen = Color(0xFF00FF66)
val AccentGold = Color(0xFFFFD700)
val ColorShieldText = Color(0x9900E5FF)

@Composable
fun MainGameLayout(viewModel: GameViewModel) {
    val prefs by viewModel.userPrefs.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = SpaceDark
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = viewModel.activeScreenState,
                animationSpec = tween(400),
                label = "ScreenCrossfade"
            ) { screen ->
                when (screen) {
                    ScreenState.MENU -> MenuScreen(viewModel, prefs)
                    ScreenState.PLAYING -> PlayingScreen(viewModel, prefs)
                    ScreenState.SHOP -> ShopScreen(viewModel, prefs)
                    ScreenState.UPGRADES -> UpgradesScreen(viewModel, prefs)
                    ScreenState.LEADERBOARD -> SharedLeaderboardScreen(viewModel, prefs)
                    ScreenState.GAME_OVER -> GameOverScreen(viewModel, prefs)
                }
            }
        }
    }
}

// 1. MENU SCREEN
@Composable
fun MenuScreen(viewModel: GameViewModel, prefs: UserPreferences) {
    val infiniteTransition = rememberInfiniteTransition(label = "menuGlow")
    val ambientGlowVal by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radialColorGlow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF281C5C).copy(alpha = ambientGlowVal),
                        SpaceDark
                    ),
                    center = Offset(500f, 400f),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        // Starfield dynamic background just for Menu Screen visual polish
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pts = listOf(
                Offset(100f, 200f), Offset(400f, 150f), Offset(800f, 350f),
                Offset(150f, 600f), Offset(600f, 750f), Offset(900f, 500f),
                Offset(300f, 1000f), Offset(700f, 1150f), Offset(100f, 1300f)
            )
            for (pt in pts) {
                drawCircle(color = Color.White.copy(alpha = 0.35f), radius = 2f, center = pt)
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Stats: Highscore and Coins
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // High score indicator (Trophy conceptually rendered with Star)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(SpaceCardBg.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF332A69), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Trophy",
                        tint = AccentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "High: ${prefs.highScore}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Coins score indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(SpaceCardBg.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF332A69), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clickable { viewModel.addCheatCoins() } // Secret debug tap to add coins
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Coins",
                        tint = AccentGoogleGold(), // nice gold
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${prefs.totalCoins} G",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Title and Artwork Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "STAR SERPENT",
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        textAlign = TextAlign.Center
                    )
                )

                Text(
                    text = "A E R O D R A K E . I O",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = AccentNeonCyan,
                        letterSpacing = 8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                // Coils Banner Image Box
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(180.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(2.dp, Brush.linearGradient(listOf(AccentNeonCyan, AccentNeonGreen)), RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = SpaceCardBg)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cosmic_serpent_1781807468900),
                            contentDescription = "Cosmic Serpent Arena",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Gradient Overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Text(
                                text = "Fly high. Feed on stars. Dominate the skies.",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Active Skin Circle Preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFF1F1A44), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(text = "Active Skin: ", color = Color.Gray, fontSize = 12.sp)
                    Text(
                        text = viewModel.activeSkin.name,
                        color = viewModel.activeSkin.primaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(viewModel.activeSkin.primaryColor, viewModel.activeSkin.secondaryColor)
                                )
                            )
                    )
                }
            }

            // Navigation and Actions Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Interactive Play Button
                Button(
                    onClick = { viewModel.startGame() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    contentPadding = PaddingValues(),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(AccentNeonGreen, AccentNeonCyan)
                            )
                        )
                        .testTag("play_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play",
                            tint = SpaceDark,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LAUNCH SERPENT",
                            color = SpaceDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom Navigation Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Skins shop button (Brush)
                    IconButtonWithLabel(
                        icon = Icons.Filled.Edit,
                        label = "Skins",
                        tag = "skins_tab",
                        onClick = { viewModel.setScreen(ScreenState.SHOP) }
                    )

                    // Stats Upgrades button (Build / wrench)
                    IconButtonWithLabel(
                        icon = Icons.Filled.Build,
                        label = "Upgrades",
                        tag = "upgrades_tab",
                        onClick = { viewModel.setScreen(ScreenState.UPGRADES) }
                    )

                    // Top Leaderboard button (List)
                    IconButtonWithLabel(
                        icon = Icons.Filled.List,
                        label = "Ranks",
                        tag = "leaderboard_tab",
                        onClick = { viewModel.setScreen(ScreenState.LEADERBOARD) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun IconButtonWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(SpaceCardBg)
                .border(1.dp, Color(0xFF2C245E), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = AccentNeonCyan,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// 2. SKINS SHOP
@Composable
fun ShopScreen(viewModel: GameViewModel, prefs: UserPreferences) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setScreen(ScreenState.MENU) },
                    modifier = Modifier.background(SpaceCardBg, CircleShape)
                ) {
                    Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "COSMIC SKINS",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFF241D4E), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Star, contentDescription = "Gold", tint = AccentGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${prefs.totalCoins}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(ALL_SKINS) { skin ->
                    val isOwned = prefs.purchasedSkinIds.contains(skin.id)
                    val isSelected = prefs.selectedSkinId == skin.id

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) skin.primaryColor else Color(0xFF251F4E),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clip(RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFF1E1844) else SpaceCardBg
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Left Side: Colors Visual Preview
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(skin.primaryColor, skin.secondaryColor)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Simulated snake trail head in preview icon
                                    Canvas(modifier = Modifier.fillMaxSize(0.6f)) {
                                        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = size.minDimension / 4)
                                    }
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column {
                                    Text(
                                        text = skin.name,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Wing style: ${skin.wingType.replaceFirstChar { it.uppercase() }}",
                                        color = Color.Gray,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            // Right Side: Action Button
                            Box(modifier = Modifier.testTag("skin_purchase_row_${skin.id}")) {
                                if (isSelected) {
                                    Button(
                                        onClick = {},
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D3328)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(imageVector = Icons.Filled.Check, contentDescription = "Active", tint = AccentNeonGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "EQUIPPED", color = AccentNeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }
                                } else if (isOwned) {
                                    Button(
                                        onClick = { viewModel.selectSkin(skin.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF271F5C)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(text = "EQUIP", color = AccentNeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.buySkin(skin) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                        contentPadding = PaddingValues(),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (prefs.totalCoins >= skin.price) {
                                                    Brush.linearGradient(listOf(Color(0xFF8E24AA), Color(0xFFD81B60)))
                                                } else {
                                                    Brush.linearGradient(listOf(Color.DarkGray, Color.Gray))
                                                }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(imageVector = Icons.Filled.Star, contentDescription = "Price", tint = AccentGold, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = "${skin.price}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class UpgradeItem(
    val id: String,
    val title: String,
    val desc: String,
    val currentLevel: Int,
    val baseCost: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tintColor: Color
)

// 3. STAT UPGRADES
@Composable
fun UpgradesScreen(viewModel: GameViewModel, prefs: UserPreferences) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setScreen(ScreenState.MENU) },
                    modifier = Modifier.background(SpaceCardBg, CircleShape)
                ) {
                    Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "UPGRADE CORE",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFF241D4E), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Star, contentDescription = "Gold", tint = AccentGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${prefs.totalCoins}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val upgradesList = listOf(
                UpgradeItem("speed", "Speed Engine", "Boost and standard velocity of flying serpent.", prefs.speedLevel, 200, Icons.Filled.PlayArrow, AccentNeonCyan),
                UpgradeItem("size", "Starting Girth", "Increases your initial tail length and body girth.", prefs.sizeLevel, 250, Icons.Filled.Add, AccentNeonGreen),
                UpgradeItem("magnet", "Prism Magnet", "Sucks distant stellar food gems from wider fields.", prefs.magnetLevel, 300, Icons.Filled.Star, AccentGold),
                UpgradeItem("coin", "Midas Blessing", "Allows multiplier rolls on gold drops.", prefs.coinLevel, 400, Icons.Filled.Star, Color(0xFFFF4081))
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(upgradesList) { item ->
                    val isMaxed = item.currentLevel >= 5
                    val currentCost = item.baseCost + (item.currentLevel - 1) * item.baseCost
                    val canAfford = prefs.totalCoins >= currentCost

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF2B225E), RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = SpaceCardBg)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.tintColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (isMaxed) {
                                    Text(
                                        text = "MAX LEVEL",
                                        color = AccentNeonCyan,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    )
                                } else {
                                    Button(
                                        onClick = { viewModel.buyUpgrade(item.id) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (canAfford) Color(0xFF3B1E7C) else Color.DarkGray
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("upgrade_btn_${item.id}")
                                    ) {
                                        Icon(imageVector = Icons.Filled.Star, contentDescription = "Coin", tint = AccentGold, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "$currentCost", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = item.desc, color = Color.Gray, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(12.dp))

                            // Level Progress dots indicators
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (i in 1..5) {
                                    val achieved = i <= item.currentLevel
                                    val color = if (achieved) item.tintColor else Color(0xFF1B1630)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(color)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. LEADERBOARD / RANKS
@Composable
fun SharedLeaderboardScreen(viewModel: GameViewModel, prefs: UserPreferences) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setScreen(ScreenState.MENU) },
                    modifier = Modifier.background(SpaceCardBg, CircleShape)
                ) {
                    Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "SKY CHAMPIONS",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(modifier = Modifier.size(48.dp)) {} // empty space for balance
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Global mock sky list of legendary serpent players
            val mockLegends = listOf(
                Pair("DracoVortex", 7430),
                Pair("PulsarLord", 5520),
                Pair("NebulaNoodle", 4100),
                Pair("AlphaWyrm", 3450),
                Pair("Your Record", prefs.highScore),
                Pair("SolarStreak", 1950),
                Pair("SkyDancer", 1300),
                Pair("N00bSlither", 430)
            ).sortedByDescending { it.second }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(mockLegends.size) { index ->
                    val pair = mockLegends[index]
                    val isPlayer = pair.first == "Your Record"

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isPlayer) AccentNeonCyan else Color(0xFF28205C),
                                RoundedCornerShape(12.dp)
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPlayer) Color(0xFF1D1B4B) else SpaceCardBg
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Position Number Medal
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when (index) {
                                                0 -> AccentGold
                                                1 -> Color(0xFFC0C0C0)
                                                2 -> Color(0xFFCD7F32)
                                                else -> Color(0xFF2C2456)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = if (index < 3) SpaceDark else Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Text(
                                    text = pair.first,
                                    color = if (isPlayer) AccentNeonCyan else Color.White,
                                    fontWeight = if (isPlayer) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                            }

                            Text(
                                text = "${pair.second} PTS",
                                color = if (isPlayer) AccentNeonGreen else AccentGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// 5. COMPANION PLAYING HUD & CANVAS RENDER
@Composable
fun PlayingScreen(viewModel: GameViewModel, prefs: UserPreferences) {
    val engine = viewModel.gameEngine
    val state = remember { mutableStateOf(0) } // Forces local refresh triggers

    // Custom Animation flutter variable to beat wings organically
    val wingMultiplier = rememberInfiniteTransition("wingBeat")
    val currentWingSwing by wingMultiplier.animateFloat(
        initialValue = -0.6f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(280, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wingFlutter"
    )

    // Setup local game frame ticker using Display VSYNC
    LaunchedEffect(viewModel.isPaused) {
        while (!viewModel.isPaused && viewModel.activeScreenState == ScreenState.PLAYING) {
            withFrameNanos {
                // Force compose recomposition node
                state.value = state.value + 1
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceDark)
    ) {
        // High fidelity game canvas rendering all dynamic sprites
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            engine.handleJoystickInput(offset.x, offset.y, size.width.toFloat(), size.height.toFloat())
                        },
                        onDrag = { change, _ ->
                            engine.handleJoystickInput(change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat())
                        },
                        onDragEnd = {
                            engine.releaseJoystick()
                        },
                        onDragCancel = {
                            engine.releaseJoystick()
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val viewWidth = size.width
                val viewHeight = size.height

                // Draw parallax scrolling space background grid
                drawParallaxStarfield(engine)

                // Draw arena borders
                drawArenaGridBounds(engine, viewWidth, viewHeight)

                // Draw Star food targets
                drawStellarFoodStars(engine, viewWidth, viewHeight)

                // Draw Active Power-up containers
                drawArenaPowerups(engine, viewWidth, viewHeight)

                // Draw AI Bots
                drawSerpentBots(engine, currentWingSwing, viewWidth, viewHeight)

                // Draw Player
                drawSerpentPlayer(engine, currentWingSwing, viewModel.activeSkin, viewWidth, viewHeight)

                // Draw Particles explosions
                drawExplosionParticles(engine, viewWidth, viewHeight)
            }
        }

        // --- STACKED FLOATING HUD ELEMENTS ---

        // Top Left Profile card
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
                .align(Alignment.TopStart)
        ) {
            Row(
                modifier = Modifier
                    .background(SpaceDark.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF332062), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Power",
                    tint = AccentNeonCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Size: ${viewModel.currentRunScore}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.width(14.dp))
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Run coins",
                    tint = AccentGold,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${viewModel.currentRunCoins}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = viewModel.currentRunTime,
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = String.format("Risk: %.1fx", engine.difficultyLevel),
                    color = when {
                        engine.difficultyLevel > 1.35f -> Color(0xFFFF3D00) // red hot difficulty
                        engine.difficultyLevel > 1.05f -> Color(0xFFFFC107) // intermediate difficulty
                        engine.difficultyLevel < 0.95f -> Color(0xFF00E676) // easy mode
                        else -> AccentNeonCyan
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Show current active powerups under profile with neat ticks
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (engine.shieldTimeRemaining > 0) {
                    PowerupHUDBadge(label = "SHIELD", color = Color(0xFF00E5FF), timer = engine.shieldTimeRemaining)
                }
                if (engine.magnetTimeRemaining > 0) {
                    PowerupHUDBadge(label = "MAGNET", color = Color(0xFFFFD700), timer = engine.magnetTimeRemaining)
                }
                if (engine.multiplierTimeRemaining > 0) {
                    PowerupHUDBadge(label = "2X SCORE", color = Color(0xFFFF1744), timer = engine.multiplierTimeRemaining)
                }
                if (engine.speedBoostTimeRemaining > 0) {
                    PowerupHUDBadge(label = "SPEED BURST", color = Color(0xFFFF1D8F), timer = engine.speedBoostTimeRemaining)
                }
                if (engine.stunTimeRemaining > 0) {
                    PowerupHUDBadge(label = "STUN PUSH", color = Color(0xFF7C4DFF), timer = engine.stunTimeRemaining)
                }
            }
        }

        // Top Right Leaderboard display
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
                .align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End
        ) {
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .background(SpaceDark.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF2E2452), RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                Column {
                    Text(
                        text = "LEADERBOARD",
                        color = AccentNeonCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        textAlign = TextAlign.Center
                    )

                    engine.totalLeaderboard.take(5).forEachIndexed { id, pair ->
                        val isSelf = pair.first == "You (AeroDrake)"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelf) Color(0xFF1E3C30) else Color.Transparent,
                                    RoundedCornerShape(3.dp)
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${id + 1}. ${pair.first}",
                                color = if (isSelf) AccentNeonGreen else Color.White,
                                fontSize = 10.sp,
                                fontWeight = if (isSelf) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                            Text(
                                text = "${pair.second}",
                                color = if (isSelf) AccentNeonGreen else AccentGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Minimap rendering widget block for navigational polish
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .background(SpaceDark.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF2C2456), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val mapW = size.width
                    val mapH = size.height

                    // Draw player centroid dot
                    val playerMapX = (engine.playerHeadX / GameEngine.ARENA_WIDTH) * mapW
                    val playerMapY = (engine.playerHeadY / GameEngine.ARENA_HEIGHT) * mapH
                    drawCircle(color = AccentNeonGreen, radius = 3.5f, center = Offset(playerMapX, playerMapY))

                    // Draw bot centroid dots
                    for (bot in engine.activeBots) {
                        if (!bot.isDead) {
                            val bx = (bot.headX / GameEngine.ARENA_WIDTH) * mapW
                            val by = (bot.headY / GameEngine.ARENA_HEIGHT) * mapH
                            drawCircle(color = bot.colorPrimary, radius = 2f, center = Offset(bx, by))
                        }
                    }
                }
            }
        }

        // Bottom Left virtual Joystick visuals base layer
        if (engine.isDraggingJoystick) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                // Large joystick background boundary frame centering to click down
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = 130f,
                        center = Offset(engine.joystickCenterX, engine.joystickCenterY)
                    )
                    drawCircle(
                        color = AccentNeonCyan.copy(alpha = 0.15f),
                        radius = 130f,
                        center = Offset(engine.joystickCenterX, engine.joystickCenterY),
                        style = Stroke(width = 3f)
                    )

                    // Moving controller knob
                    drawCircle(
                        color = AccentNeonCyan.copy(alpha = 0.7f),
                        radius = 45f,
                        center = Offset(engine.joystickKnobX, engine.joystickKnobY)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.5f),
                        radius = 45f,
                        center = Offset(engine.joystickKnobX, engine.joystickKnobY),
                        style = Stroke(width = 2f)
                    )
                }
            }
        } else {
            // Friendly instruction overlay label helper on center bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(32.dp)
                    .background(SpaceDark.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "DRAG / SWIPE ANYWHERE TO STEER",
                    color = AccentNeonCyan.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        // Bottom Right Speed Boost Button action panel
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Pause button
                IconButton(
                    onClick = { viewModel.togglePause() },
                    modifier = Modifier
                        .background(SpaceCardBg.copy(alpha = 0.8f), CircleShape)
                        .border(1.dp, Color(0xFF2B2256), CircleShape)
                        .size(44.dp)
                ) {
                    Icon(
                        imageVector = if (viewModel.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Close,
                        contentDescription = "Pause",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Fuel circular indicators surrounding boost button
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { viewModel.setPlayerBoosting(true) },
                                onDrag = { _, _ -> },
                                onDragEnd = { viewModel.setPlayerBoosting(false) },
                                onDragCancel = { viewModel.setPlayerBoosting(false) }
                            )
                        }
                        .testTag("boost_action_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Background boost progress indicator circle frame
                        drawCircle(
                            color = Color(0xFF1B1638),
                            radius = size.minDimension / 2,
                            style = Stroke(width = 6f)
                        )
                        // Active boost energy bar segments arcs
                        drawArc(
                            color = Color(0xFFFF1744),
                            startAngle = -90f,
                            sweepAngle = 360f * engine.boostEnergyLeft,
                            useCenter = false,
                            style = Stroke(width = 6f)
                        )
                    }

                    // Floating core knob circle
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (engine.isPlayerBoosting) {
                                        listOf(Color(0xFFFF1744), Color(0xFFFF8A80))
                                    } else {
                                        listOf(Color(0xFF8C00E0), Color(0xFF4A148C))
                                    }
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Boost",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "BOOST",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }

        // Pause Fullscreen Dialog overlay
        if (viewModel.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .width(280.dp)
                        .border(1.dp, Color(0xFF472898), RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = SpaceCardBg),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "GAME PAUSED",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        HorizontalDivider(color = Color(0xFF2F2458), modifier = Modifier.padding(bottom = 16.dp))

                        Button(
                            onClick = { viewModel.togglePause() },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentNeonGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "RESUME FLIGHT", color = SpaceDark, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                viewModel.triggerPlayerCrash() // End game immediately
                                viewModel.setScreen(ScreenState.MENU)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBD143C)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "ABANDON RUN", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PowerupHUDBadge(label: String, color: Color, timer: Float) {
    Row(
        modifier = Modifier
            .background(color.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label (${timer.toInt()}s)",
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// 6. GAME OVER SCORE REPORT CARD PANEL
@Composable
fun GameOverScreen(viewModel: GameViewModel, prefs: UserPreferences) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Crashed",
                tint = Color(0xFFFF1744),
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "SERPENT CRASHED",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Text(
                text = "Your aero flight has dissolved into star dust.",
                color = Color.Gray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Score report card
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .border(2.dp, Brush.linearGradient(listOf(Color(0xFF8C00E0), Color(0xFFFF1744))), RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = SpaceCardBg),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "FLIGHT METRICS",
                        color = AccentNeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )

                    // Scoring
                    HUDMetricRow(label = "Final Girth (Size):", value = "${viewModel.currentRunScore} pts")
                    HUDMetricRow(label = "Peak Leaderboard Rank:", value = "#${viewModel.highestLeadRank}")
                    HUDMetricRow(label = "Cosmic Travel Time:", value = viewModel.currentRunTime)
                    HUDMetricRow(label = "Stellar Gold Gifted:", value = "+${viewModel.currentRunCoins} G")

                    HorizontalDivider(color = Color(0xFF2C2455), modifier = Modifier.padding(vertical = 12.dp))

                    HUDMetricRow(label = "All-Time Best Size:", value = "${prefs.highScore} pts", tint = AccentNeonGreen)
                    HUDMetricRow(label = "Bank Balance Available:", value = "${prefs.totalCoins} G", tint = AccentGold)
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Quick Actions Buttons
            Button(
                onClick = { viewModel.startGame() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(Brush.linearGradient(listOf(AccentNeonGreen, AccentNeonCyan)))
                    .testTag("respawn_action_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Retry", tint = SpaceDark)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "FLIGHT AGAIN", color = SpaceDark, fontWeight = FontWeight.Black, fontSize = 15.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .border(1.dp, Color(0xFF3C316C), RoundedCornerShape(27.dp))
                    .clickable { viewModel.setScreen(ScreenState.MENU) },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "RETURN TO COCKPIT", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun HUDMetricRow(label: String, value: String, tint: Color = Color.White) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Color.Gray, fontSize = 12.sp)
        Text(text = value, color = tint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

fun AccentGoogleGold() = Color(0xFFF1C40F)


// ==========================================
// HIGH PERFORMANCE DRAWING CANVAS SUBROUTINES
// ==========================================

private fun DrawScope.drawParallaxStarfield(engine: GameEngine) {
    val px = engine.playerHeadX
    val py = engine.playerHeadY

    val width = size.width
    val height = size.height

    // Parallax Layer 1 (Slow static distant dust)
    val layer1Factor = 0.08f
    val l1Points = listOf(
        Offset(200f, 150f), Offset(600f, 300f), Offset(1000f, 120f),
        Offset(300f, 500f), Offset(800f, 650f), Offset(1200f, 480f),
        Offset(150f, 850f), Offset(700f, 900f), Offset(1100f, 1050f),
        Offset(400f, 1200f), Offset(900f, 1350f), Offset(100f, 100f)
    )
    for (pt in l1Points) {
        var ox = pt.x - (px * layer1Factor)
        var oy = pt.y - (py * layer1Factor)

        ox = (ox % width + width) % width
        oy = (oy % height + height) % height

        drawCircle(color = Color.White.copy(alpha = 0.25f), radius = 1.2f, center = Offset(ox, oy))
    }

    // Parallax Layer 2 (Slightly faster glowing stellar bodies)
    val layer2Factor = 0.22f
    val l2Points = listOf(
        Offset(100f, 400f), Offset(750f, 200f), Offset(1150f, 600f),
        Offset(450f, 950f), Offset(950f, 1100f), Offset(250f, 1300f),
        Offset(800f, 1400f), Offset(600f, 50f), Offset(1350f, 850f)
    )
    for (pt in l2Points) {
        var ox = pt.x - (px * layer2Factor)
        var oy = pt.y - (py * layer2Factor)

        ox = (ox % width + width) % width
        oy = (oy % height + height) % height

        drawCircle(color = Color(0xFF00FFCC).copy(alpha = 0.4f), radius = 2f, center = Offset(ox, oy))
    }
}

private fun DrawScope.drawArenaGridBounds(engine: GameEngine, viewW: Float, viewH: Float) {
    val camX = viewW / 2 - engine.playerHeadX
    val camY = viewH / 2 - engine.playerHeadY

    val arenaW = GameEngine.ARENA_WIDTH
    val arenaH = GameEngine.ARENA_HEIGHT

    val left = camX
    val top = camY
    val right = camX + arenaW
    val bottom = camY + arenaH

    drawRect(
        color = Color(0xFF1E1744),
        topLeft = Offset(left, top),
        size = Size(arenaW, arenaH),
        style = Stroke(width = 12f)
    )

    val gridSpace = 150f
    var startGridX = (engine.playerHeadX - viewW / 2) - ((engine.playerHeadX - viewW / 2) % gridSpace)
    startGridX = startGridX.coerceAtLeast(0f)
    val endGridX = (engine.playerHeadX + viewW / 2).coerceAtMost(arenaW)

    var currentX = startGridX
    while (currentX <= endGridX) {
        val mappedX = currentX + camX
        drawLine(
            color = Color(0xFF332A69).copy(alpha = 0.15f),
            start = Offset(mappedX, top),
            end = Offset(mappedX, bottom),
            strokeWidth = 2f
        )
        currentX += gridSpace
    }

    var startGridY = (engine.playerHeadY - viewH / 2) - ((engine.playerHeadY - viewH / 2) % gridSpace)
    startGridY = startGridY.coerceAtLeast(0f)
    val endGridY = (engine.playerHeadY + viewH / 2).coerceAtMost(arenaH)

    var currentY = startGridY
    while (currentY <= endGridY) {
        val mappedY = currentY + camY
        drawLine(
            color = Color(0xFF332A69).copy(alpha = 0.15f),
            start = Offset(left, mappedY),
            end = Offset(right, mappedY),
            strokeWidth = 2f
        )
        currentY += gridSpace
    }
}

private fun DrawScope.drawStellarFoodStars(engine: GameEngine, viewW: Float, viewH: Float) {
    val camX = viewW / 2 - engine.playerHeadX
    val camY = viewH / 2 - engine.playerHeadY

    for (food in engine.activeFoods) {
        val fx = food.x + camX
        val fy = food.y + camY

        if (fx < -50f || fx > viewW + 50f || fy < -50f || fy > viewH + 50f) {
            continue
        }

        val baseRad = if (food.isGolden) 10f else 6f
        drawCircle(
            color = food.color.copy(alpha = 0.35f),
            radius = baseRad * 2.5f,
            center = Offset(fx, fy)
        )

        drawCircle(
            color = food.color,
            radius = baseRad,
            center = Offset(fx, fy)
        )
        drawCircle(
            color = Color.White,
            radius = baseRad * 0.4f,
            center = Offset(fx, fy)
        )
    }
}

private fun DrawScope.drawArenaPowerups(engine: GameEngine, viewW: Float, viewH: Float) {
    val camX = viewW / 2 - engine.playerHeadX
    val camY = viewH / 2 - engine.playerHeadY

    for (item in engine.activePowerups) {
        val px = item.x + camX
        val py = item.y + camY

        if (px < -100f || px > viewW + 100f || py < -100f || py > viewH + 100f) {
            continue
        }

        val color = when (item.type) {
            PowerupType.SHIELD -> Color(0xFF00E5FF)
            PowerupType.MAGNET -> Color(0xFFFFEA00)
            PowerupType.MULTIPLIER -> Color(0xFFFF1744)
            PowerupType.COIN_RUSH -> Color(0xFF00FF00)
            PowerupType.SPEED_BOOST -> Color(0xFFFF1D8F)
            PowerupType.STUN_PULSE -> Color(0xFF7C4DFF)
        }

        drawCircle(
            color = color.copy(alpha = 0.15f),
            radius = item.radius * 2f,
            center = Offset(px, py)
        )
        drawCircle(
            color = color.copy(alpha = 0.6f),
            radius = item.radius,
            style = Stroke(width = 3f),
            center = Offset(px, py)
        )

        drawCircle(
            color = Color.White,
            radius = item.radius * 0.4f,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawSerpentBots(
    engine: GameEngine,
    wingSwing: Float,
    viewW: Float,
    viewH: Float
) {
    val camX = viewW / 2 - engine.playerHeadX
    val camY = viewH / 2 - engine.playerHeadY

    for (bot in engine.activeBots) {
        if (bot.isDead || bot.segments.isEmpty()) continue

        val sSize = bot.segments.size
        for (i in sSize - 1 downTo 1) {
            val pt = bot.segments[i]
            val sx = pt.x + camX
            val sy = pt.y + camY

            if (sx < -80f || sx > viewW + 80f || sy < -80f || sy > viewH + 80f) {
                continue
            }

            val factor = i.toFloat() / sSize
            val ratioRadius = bot.radius * (1f - factor * 0.45f)

            drawCircle(
                color = Color.Black.copy(alpha = 0.4f),
                radius = ratioRadius,
                center = Offset(sx + 2f, sy + 3f)
            )

            val color = if (bot.stunTimer > 0f) {
                Color(0xFF4A68B0) // ice blue
            } else {
                if (i % 2 == 0) bot.colorPrimary else bot.colorSecondary
            }
            drawCircle(
                color = color,
                radius = ratioRadius,
                center = Offset(sx, sy)
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = ratioRadius * 0.35f,
                center = Offset(sx - ratioRadius * 0.15f, sy - ratioRadius * 0.15f)
            )
        }

        val hx = bot.headX + camX
        val hy = bot.headY + camY

        if (hx >= -100f && hx <= viewW + 100f && hy >= -100f && hy <= viewH + 100f) {
            // Frozen indicator circle aura on head
            if (bot.stunTimer > 0f) {
                drawCircle(
                    color = Color(0xFF80D8FF).copy(alpha = 0.5f),
                    radius = bot.radius * 1.3f,
                    style = Stroke(width = 3f),
                    center = Offset(hx, hy)
                )
            }

            drawCircle(
                color = Color.Black.copy(alpha = 0.5f),
                radius = bot.radius * 1.05f,
                center = Offset(hx + 3f, hy + 4f)
            )

            val headColor = if (bot.stunTimer > 0f) Color(0xFF5582CE) else bot.colorPrimary
            drawCircle(
                color = headColor,
                radius = bot.radius,
                center = Offset(hx, hy)
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.6f),
                radius = bot.radius,
                style = Stroke(width = 2.5f),
                center = Offset(hx, hy)
            )

            drawSerpentWings(
                headX = hx,
                headY = hy,
                angle = bot.angle,
                radius = bot.radius,
                wingSwing = wingSwing,
                wingType = "dragon",
                primaryColor = bot.colorSecondary,
                secondaryColor = bot.colorPrimary
            )

            val eyeOffsetDist = bot.radius * 0.45f
            val eyeLeftAngle = bot.angle - 0.65f
            val eyeRightAngle = bot.angle + 0.65f

            val elX = hx + cos(eyeLeftAngle) * eyeOffsetDist
            val elY = hy + sin(eyeLeftAngle) * eyeOffsetDist
            val erX = hx + cos(eyeRightAngle) * eyeOffsetDist
            val erY = hy + sin(eyeRightAngle) * eyeOffsetDist

            drawCircle(color = Color.White, radius = bot.radius * 0.22f, center = Offset(elX, elY))
            drawCircle(color = Color.White, radius = bot.radius * 0.22f, center = Offset(erX, erY))

            drawCircle(color = Color.Black, radius = bot.radius * 0.1f, center = Offset(elX, elY))
            drawCircle(color = Color.Black, radius = bot.radius * 0.1f, center = Offset(erX, erY))
        }
    }
}

private fun DrawScope.drawSerpentPlayer(
    engine: GameEngine,
    wingSwing: Float,
    skin: SerpentSkin,
    viewW: Float,
    viewH: Float
) {
    val camX = viewW / 2 - engine.playerHeadX
    val camY = viewH / 2 - engine.playerHeadY

    if (engine.playerSegments.isEmpty()) return

    val pSize = engine.playerSegments.size
    for (i in pSize - 1 downTo 1) {
        val pt = engine.playerSegments[i]
        val sx = pt.x + camX
        val sy = pt.y + camY

        if (sx < -80f || sx > viewW + 80f || sy < -80f || sy > viewH + 80f) {
            continue
        }

        val factor = i.toFloat() / pSize
        val ratioRadius = engine.playerRadius * (1f - factor * 0.42f)

        drawCircle(
            color = Color.Black.copy(alpha = 0.4f),
            radius = ratioRadius,
            center = Offset(sx + 3f, sy + 4f)
        )

        val color = if (i % 2 == 0) skin.primaryColor else skin.secondaryColor
        drawCircle(
            color = color,
            radius = ratioRadius,
            center = Offset(sx, sy)
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = ratioRadius * 0.35f,
            center = Offset(sx - ratioRadius * 0.1f, sy - ratioRadius * 0.1f)
        )
    }

    val hx = engine.playerHeadX + camX
    val hy = engine.playerHeadY + camY

    // 1. Draw glowing protective shield aura if active
    if (engine.shieldTimeRemaining > 0f) {
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = 0.15f),
            radius = engine.playerRadius * 1.8f,
            center = Offset(hx, hy)
        )
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = 0.45f),
            radius = engine.playerRadius * 1.7f,
            style = Stroke(width = 3.5f),
            center = Offset(hx, hy)
        )
    }

    // 2. Draw glowing neon speed burst afterburner aura if active
    if (engine.speedBoostTimeRemaining > 0f) {
        drawCircle(
            color = Color(0xFFFF1D8F).copy(alpha = 0.16f),
            radius = engine.playerRadius * 1.6f,
            center = Offset(hx, hy)
        )
        drawCircle(
            color = Color(0xFFFF1D8F).copy(alpha = 0.5f),
            radius = engine.playerRadius * 1.45f,
            style = Stroke(width = 4f),
            center = Offset(hx, hy)
        )
    }

    drawCircle(
        color = Color.Black.copy(alpha = 0.6f),
        radius = engine.playerRadius * 1.1f,
        center = Offset(hx + 4f, hy + 5f)
    )

    drawCircle(
        color = skin.primaryColor,
        radius = engine.playerRadius,
        center = Offset(hx, hy)
    )

    drawCircle(
        color = Color.White.copy(alpha = 0.82f),
        radius = engine.playerRadius,
        style = Stroke(width = 3f),
        center = Offset(hx, hy)
    )

    drawSerpentWings(
        headX = hx,
        headY = hy,
        angle = engine.playerAngle,
        radius = engine.playerRadius,
        wingSwing = wingSwing,
        wingType = skin.wingType,
        primaryColor = skin.primaryColor,
        secondaryColor = skin.secondaryColor
    )

    val eyeOffsetDist = engine.playerRadius * 0.45f
    val eyeLeftAngle = engine.playerAngle - 0.60f
    val eyeRightAngle = engine.playerAngle + 0.60f

    val elX = hx + cos(eyeLeftAngle) * eyeOffsetDist
    val elY = hy + sin(eyeLeftAngle) * eyeOffsetDist
    val erX = hx + cos(eyeRightAngle) * eyeOffsetDist
    val erY = hy + sin(eyeRightAngle) * eyeOffsetDist

    drawCircle(color = Color.White, radius = engine.playerRadius * 0.25f, center = Offset(elX, elY))
    drawCircle(color = Color.White, radius = engine.playerRadius * 0.25f, center = Offset(erX, erY))

    drawCircle(color = SpaceDark, radius = engine.playerRadius * 0.12f, center = Offset(elX, elY))
    drawCircle(color = SpaceDark, radius = engine.playerRadius * 0.12f, center = Offset(erX, erY))
}

private fun DrawScope.drawExplosionParticles(engine: GameEngine, viewW: Float, viewH: Float) {
    val camX = viewW / 2 - engine.playerHeadX
    val camY = viewH / 2 - engine.playerHeadY

    for (p in engine.activeParticles) {
        val px = p.x + camX
        val py = p.y + camY

        if (px < -10f || px > viewW + 10f || py < -10f || py > viewH + 10f) {
            continue
        }

        drawCircle(
            color = p.color.copy(alpha = p.alpha),
            radius = p.size,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawSerpentWings(
    headX: Float,
    headY: Float,
    angle: Float,
    radius: Float,
    wingSwing: Float,
    wingType: String,
    primaryColor: Color,
    secondaryColor: Color
) {
    val leftWingPath = Path()
    val rightWingPath = Path()

    val wingSpan = radius * 2.2f
    val flapScale = 0.5f + wingSwing * 0.25f

    val perpLeft = angle - PI.toFloat() / 2
    val perpRight = angle + PI.toFloat() / 2

    val rootL_X = headX + cos(perpLeft) * radius * 0.4f
    val rootL_Y = headY + sin(perpLeft) * radius * 0.4f
    val rootR_X = headX + cos(perpRight) * radius * 0.4f
    val rootR_Y = headY + sin(perpRight) * radius * 0.4f

    when (wingType) {
        "dragon" -> {
            val tipL_X = rootL_X + cos(perpLeft - 0.2f * wingSwing) * wingSpan
            val tipL_Y = rootL_Y + sin(perpLeft - 0.2f * wingSwing) * wingSpan * flapScale
            val tipR_X = rootR_X + cos(perpRight + 0.2f * wingSwing) * wingSpan
            val tipR_Y = rootR_Y + sin(perpRight + 0.2f * wingSwing) * wingSpan * flapScale

            leftWingPath.moveTo(rootL_X, rootL_Y)
            leftWingPath.quadraticTo(
                headX + cos(perpLeft) * radius * 1.5f,
                headY + sin(perpLeft) * radius * 1.5f * flapScale,
                tipL_X, tipL_Y
            )
            leftWingPath.lineTo(tipL_X - cos(angle) * radius * 0.8f, tipL_Y - sin(angle) * radius * 0.8f)
            leftWingPath.quadraticTo(
                headX + cos(perpLeft - 0.4f) * radius * 1.0f,
                headY + sin(perpLeft - 0.4f) * radius * 1.0f * flapScale,
                rootL_X, rootL_Y
            )

            rightWingPath.moveTo(rootR_X, rootR_Y)
            rightWingPath.quadraticTo(
                headX + cos(perpRight) * radius * 1.5f,
                headY + sin(perpRight) * radius * 1.5f * flapScale,
                tipR_X, tipR_Y
            )
            rightWingPath.lineTo(tipR_X - cos(angle) * radius * 0.8f, tipR_Y - sin(angle) * radius * 0.8f)
            rightWingPath.quadraticTo(
                headX + cos(perpRight + 0.4f) * radius * 1.0f,
                headY + sin(perpRight + 0.4f) * radius * 1.0f * flapScale,
                rootR_X, rootR_Y
            )

            drawPath(path = leftWingPath, color = primaryColor.copy(alpha = 0.85f))
            drawPath(path = rightWingPath, color = primaryColor.copy(alpha = 0.85f))
        }
        "cyber", "angel" -> {
            val tipL_X = rootL_X + cos(perpLeft - 0.3f * wingSwing) * wingSpan * 1.2f
            val tipL_Y = rootL_Y + sin(perpLeft - 0.3f * wingSwing) * wingSpan * 1.2f * flapScale
            val tipR_X = rootR_X + cos(perpRight + 0.3f * wingSwing) * wingSpan * 1.2f
            val tipR_Y = rootR_Y + sin(perpRight + 0.3f * wingSwing) * wingSpan * 1.2f * flapScale

            leftWingPath.moveTo(rootL_X, rootL_Y)
            leftWingPath.quadraticTo(
                headX + cos(perpLeft + 0.2f) * radius * 1.8f,
                headY + sin(perpLeft + 0.2f) * radius * 1.8f * flapScale,
                tipL_X, tipL_Y
            )
            leftWingPath.quadraticTo(
                headX + cos(perpLeft - 0.5f) * radius * 1.2f,
                headY + sin(perpLeft - 0.5f) * radius * 1.2f * flapScale,
                rootL_X, rootL_Y
            )

            rightWingPath.moveTo(rootR_X, rootR_Y)
            rightWingPath.quadraticTo(
                headX + cos(perpRight - 0.2f) * radius * 1.8f,
                headY + sin(perpRight - 0.2f) * radius * 1.8f * flapScale,
                tipR_X, tipR_Y
            )
            rightWingPath.quadraticTo(
                headX + cos(perpRight + 0.5f) * radius * 1.2f,
                headY + sin(perpRight + 0.5f) * radius * 1.2f * flapScale,
                rootR_X, rootR_Y
            )

            val bloomColor = if (wingType == "cyber") ColorShieldText else Color.White
            drawPath(path = leftWingPath, color = bloomColor.copy(alpha = 0.75f))
            drawPath(path = rightWingPath, color = bloomColor.copy(alpha = 0.75f))

            drawPath(path = leftWingPath, color = secondaryColor.copy(alpha = 0.4f), style = Stroke(width = 4f))
            drawPath(path = rightWingPath, color = secondaryColor.copy(alpha = 0.4f), style = Stroke(width = 4f))
        }
        else -> {
            val tipL_X = rootL_X + cos(perpLeft) * wingSpan
            val tipL_Y = rootL_Y + sin(perpLeft) * wingSpan * flapScale
            val tipR_X = rootR_X + cos(perpRight) * wingSpan
            val tipR_Y = rootR_Y + sin(perpRight) * wingSpan * flapScale

            leftWingPath.moveTo(rootL_X, rootL_Y)
            leftWingPath.quadraticTo(
                headX + cos(perpLeft + 0.3f) * radius * 1.6f,
                headY + sin(perpLeft + 0.3f) * radius * 1.6f * flapScale,
                tipL_X, tipL_Y
            )
            leftWingPath.quadraticTo(
                headX + cos(perpLeft - 0.3f) * radius * 1.6f,
                headY + sin(perpLeft - 0.3f) * radius * 1.6f * flapScale,
                rootL_X, rootL_Y
            )

            rightWingPath.moveTo(rootR_X, rootR_Y)
            rightWingPath.quadraticTo(
                headX + cos(perpRight - 0.3f) * radius * 1.6f,
                headY + sin(perpRight - 0.3f) * radius * 1.6f * flapScale,
                tipR_X, tipR_Y
            )
            rightWingPath.quadraticTo(
                headX + cos(perpRight + 0.3f) * radius * 1.6f,
                headY + sin(perpRight + 0.3f) * radius * 1.6f * flapScale,
                rootR_X, rootR_Y
            )

            drawPath(path = leftWingPath, color = secondaryColor.copy(alpha = 0.8f))
            drawPath(path = rightWingPath, color = secondaryColor.copy(alpha = 0.8f))
        }
    }
}
