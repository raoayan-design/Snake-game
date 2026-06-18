package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.*

// Vector point for simple math
data class GamePoint(var x: Float, var y: Float) {
    fun distanceTo(other: GamePoint): Float {
        val dx = x - other.x
        val dy = y - other.y
        return sqrt(dx * dx + dy * dy)
    }
}

enum class PowerupType {
    SHIELD,     // Invincible to all crashes
    MAGNET,     // Sucks stars from double radius
    MULTIPLIER, // Eaten points generate 2x size
    COIN_RUSH,  // Immediate gold coins spawned around player
    SPEED_BOOST,// Short burst of extreme speed
    STUN_PULSE  // Immediately stun nearby bots
}

data class Powerup(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: PowerupType,
    val radius: Float = 24f,
    var pulsePhase: Float = 0f
)

data class StarFood(
    val id: Int,
    val x: Float,
    val y: Float,
    val points: Float,
    val color: Color,
    val isGolden: Boolean = false,
    val isFromDisintegration: Boolean = false,
    var sizePulse: Float = 1.0f
)

data class GameParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var color: Color,
    var size: Float,
    var alpha: Float,
    var maxLife: Float,
    var currentLife: Float
)

data class SerpentSkin(
    val id: String,
    val name: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val price: Int,
    val isPremium: Boolean,
    val wingType: String = "classic" // classic, dragon, angel, cyber
)

// List of all available skins in Shop
val ALL_SKINS = listOf(
    SerpentSkin("neon_serpent", "Neon Azure", Color(0xFF00E5FF), Color(0xFF005FAF), 0, false, "classic"),
    SerpentSkin("crimson_pyro", "Crimson Pyro", Color(0xFFFF1744), Color(0xFFD50000), 500, true, "dragon"),
    SerpentSkin("shadow_void", "Shadow Void", Color(0xFFD500F9), Color(0xFF311B92), 1200, true, "cyber"),
    SerpentSkin("jade_wyrm", "Jade Wyrm", Color(0xFF00E676), Color(0xFFFDD835), 2000, true, "classic"),
    SerpentSkin("solar_glare", "Solar Flare", Color(0xFFFFEA00), Color(0xFFFF3D00), 3000, true, "dragon"),
    SerpentSkin("cosmic_stardust", "Cosmic Stardust", Color(0xFFECEFF1), Color(0xFFFF4081), 5000, true, "angel")
)

// Bot intelligence behaviors
enum class BotState {
    WANDERING,
    CHASING_FOOD,
    FLEEING,
    CHASING_PLAYER
}

data class BotSerpent(
    val id: String,
    val name: String,
    var headX: Float,
    var headY: Float,
    var angle: Float,
    var length: Int,
    var originalLength: Int,
    var score: Float,
    var radius: Float,
    val colorPrimary: Color,
    val colorSecondary: Color,
    val segments: ArrayList<GamePoint> = ArrayList(),
    var targetX: Float = headX,
    var targetY: Float = headY,
    var state: BotState = BotState.WANDERING,
    var isBoosting: Boolean = false,
    var stateTimer: Long = 0,
    var isDead: Boolean = false,
    var stunTimer: Float = 0f
) {
    fun updateSegments(spacing: Float) {
        if (segments.isEmpty()) {
            segments.add(GamePoint(headX, headY))
        }
        segments[0].x = headX
        segments[0].y = headY

        // Expand if length grew
        while (segments.size < length) {
            val last = segments.lastOrNull() ?: GamePoint(headX, headY)
            segments.add(GamePoint(last.x, last.y))
        }
        
        // Shrink if shrunk
        while (segments.size > length) {
            segments.removeAt(segments.size - 1)
        }

        // Segment slither following
        for (i in 1 until segments.size) {
            val prev = segments[i - 1]
            val curr = segments[i]
            val dx = prev.x - curr.x
            val dy = prev.y - curr.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist > spacing) {
                val angleToPrev = atan2(dy, dx)
                curr.x = prev.x - cos(angleToPrev) * spacing
                curr.y = prev.y - sin(angleToPrev) * spacing
            }
        }
    }
}

// Main state holder and tick simulation engine
class GameEngine {
    companion object {
        const val ARENA_WIDTH = 4000f
        const val ARENA_HEIGHT = 4000f
        const val BASE_SEGMENT_SPACING = 20f
        const val SCORE_TO_LENGTH_RATIO = 12f
    }

    // Player states
    var playerHeadX = ARENA_WIDTH / 2
    var playerHeadY = ARENA_HEIGHT / 2
    var playerAngle = -PI.toFloat() / 2
    var playerLength = 15
    var playerScore = 100f
    var playerRadius = 24f
    var playerSegments = ArrayList<GamePoint>()
    var lastPlayerHeadX = playerHeadX
    var lastPlayerHeadY = playerHeadY

    // Active power-up timers (remaining duration in seconds)
    var shieldTimeRemaining = 0f
    var magnetTimeRemaining = 0f
    var multiplierTimeRemaining = 0f
    var coinRushTimeRemaining = 0f
    var speedBoostTimeRemaining = 0f
    var stunTimeRemaining = 0f
    var difficultyLevel = 1.0f
    var lastSurvivalCoinRewardSec = 0f

    // Joystick interaction values
    var isDraggingJoystick = false
    var joystickCenterX = 0f
    var joystickCenterY = 0f
    var joystickKnobX = 0f
    var joystickKnobY = 0f
    var currentSpeedMultiplier = 1.0f

    // Speed details
    var isPlayerBoosting = false
    var boostDurationMs = 10000L
    var boostEnergyLeft = 1.0f // 0.0 to 1.0
    var playerCoinsCollected = 0

    // Upgrades modifiers set by GameViewModel
    var statStartingSpeedLevel = 1
    var statStartingSizeLevel = 1
    var statMagnetRangeLevel = 1
    var statCoinMultiplierLevel = 1

    // Game collections
    val activeFoods = ArrayList<StarFood>()
    val activePowerups = ArrayList<Powerup>()
    val activeBots = ArrayList<BotSerpent>()
    val activeParticles = ArrayList<GameParticle>()

    private var foodIdCounter = 0
    private var powerupIdCounter = 0
    var gameTimeSec = 0f
    var totalLeaderboard = ArrayList<Pair<String, Int>>() // Name to Score list

    init {
        resetGame()
    }

    fun resetGame() {
        foodIdCounter = 0
        powerupIdCounter = 0
        gameTimeSec = 0f
        playerHeadX = ARENA_WIDTH / 2
        playerHeadY = ARENA_HEIGHT / 2
        playerAngle = -PI.toFloat() / 2
        playerScore = 100f + (statStartingSizeLevel - 1) * 40f
        playerRadius = 24f + (statStartingSizeLevel - 1) * 1.5f
        playerLength = 12 + (statStartingSizeLevel - 1) * 3
        playerSegments.clear()
        playerSegments.add(GamePoint(playerHeadX, playerHeadY))
        for (i in 1 until playerLength) {
            playerSegments.add(GamePoint(playerHeadX, playerHeadY + i * BASE_SEGMENT_SPACING))
        }

        shieldTimeRemaining = 0f
        magnetTimeRemaining = 0f
        multiplierTimeRemaining = 0f
        coinRushTimeRemaining = 0f
        speedBoostTimeRemaining = 0f
        stunTimeRemaining = 0f
        difficultyLevel = 1.0f
        lastSurvivalCoinRewardSec = 0f
        boostEnergyLeft = 1.0f
        isPlayerBoosting = false
        playerCoinsCollected = 0

        activeFoods.clear()
        activePowerups.clear()
        activeBots.clear()
        activeParticles.clear()

        // Populate foods
        spawnInitialFoods()

        // Populate bots
        spawnInitialBots()
    }

    private fun spawnInitialFoods() {
        for (i in 0 until 180) {
            spawnFoodRandomly(isFromDisintegration = false)
        }
    }

    private fun spawnFoodRandomly(isFromDisintegration: Boolean = false, fixedX: Float? = null, fixedY: Float? = null) {
        val rx = fixedX ?: (30f + (ARENA_WIDTH - 60f) * RandomHolder.nextFloat())
        val ry = fixedY ?: (30f + (ARENA_HEIGHT - 60f) * RandomHolder.nextFloat())
        val isGolden = !isFromDisintegration && RandomHolder.nextFloat() < 0.08f
        val points = if (isGolden) 15f else (4f + RandomHolder.nextFloat() * 6f)
        val color = if (isGolden) {
            Color(0xFFFFD700) // Rich Gold
        } else {
            val foodColors = listOf(
                Color(0xFF00FFCC), // Cyber Cyan
                Color(0xFFFF00CC), // Hot Pink
                Color(0xFFCCFF00), // Lime Glow
                Color(0xFFFF6600), // Fire Orange
                Color(0xFF9933FF)  // Purple Star
            )
            foodColors[RandomHolder.nextInt(foodColors.size)]
        }
        activeFoods.add(
            StarFood(
                id = foodIdCounter++,
                x = rx,
                y = ry,
                points = points,
                color = color,
                isGolden = isGolden,
                isFromDisintegration = isFromDisintegration
            )
        )
    }

    private fun spawnInitialBots() {
        val botNames = listOf(
            "NebulaGlider", "VortexViper", "AlphaWyrm", "ApexPredator",
            "StarSlinker", "NovaWanderer", "VoidStalker", "GalaxyGlow",
            "SolarEater", "CosmicChaser", "SkySerpent", "SpitFire",
            "TitanWhip", "AeroElite", "InfinityGlide", "ZodiacSeeker"
        )
        for (i in 0 until 12) {
            val name = botNames[i % botNames.size]
            val bx = 100f + (ARENA_WIDTH - 200f) * RandomHolder.nextFloat()
            val by = 100f + (ARENA_HEIGHT - 200f) * RandomHolder.nextFloat()
            val scoreVal = 80f + RandomHolder.nextFloat() * 200f // Random starting size
            val lengthVal = 10 + (scoreVal / SCORE_TO_LENGTH_RATIO).toInt()
            val colorPrimary = lerpColor(Color(0xFFFF1744), Color(0xFF00E676), RandomHolder.nextFloat())
            val colorSecondary = lerpColor(Color(0xFFD500F9), Color(0xFF2979FF), RandomHolder.nextFloat())

            val bot = BotSerpent(
                id = "bot_$i",
                name = name,
                headX = bx,
                headY = by,
                angle = RandomHolder.nextFloat() * 2 * PI.toFloat(),
                length = lengthVal,
                originalLength = lengthVal,
                score = scoreVal,
                radius = 18f + (scoreVal / 120f),
                colorPrimary = colorPrimary,
                colorSecondary = colorSecondary
            )
            bot.updateSegments(BASE_SEGMENT_SPACING)
            activeBots.add(bot)
        }
    }

    private fun lerpColor(c1: Color, c2: Color, bias: Float): Color {
        val r = c1.red + (c2.red - c1.red) * bias
        val g = c1.green + (c2.green - c1.green) * bias
        val b = c1.blue + (c2.blue - c1.blue) * bias
        return Color(r, g, b, 1f)
    }

    fun handleJoystickInput(touchX: Float, touchY: Float, viewWidth: Float, viewHeight: Float) {
        if (!isDraggingJoystick) {
            isDraggingJoystick = true
            joystickCenterX = touchX
            joystickCenterY = touchY
            joystickKnobX = touchX
            joystickKnobY = touchY
        } else {
            val dX = touchX - joystickCenterX
            val dY = touchY - joystickCenterY
            val distance = sqrt(dX * dX + dY * dY)
            val maxRadius = 130f
            if (distance <= maxRadius) {
                joystickKnobX = touchX
                joystickKnobY = touchY
            } else {
                val angle = atan2(dY, dX)
                joystickKnobX = joystickCenterX + cos(angle) * maxRadius
                joystickKnobY = joystickCenterY + sin(angle) * maxRadius
            }

            // Set player target angle
            playerAngle = atan2(joystickKnobY - joystickCenterY, joystickKnobX - joystickCenterX)
        }
    }

    fun releaseJoystick() {
        isDraggingJoystick = false
        currentSpeedMultiplier = 1.0f
    }

    // Main tick update triggered by UI at screen refresh rate (deltaTime in seconds)
    fun tick(dt: Float, playerSkin: SerpentSkin) {
        if (dt <= 0f) return
        gameTimeSec += dt

        // Gradual Dynamic Difficulty Calculation based on performance (size and time)
        val scoreBias = (playerScore - 120f) / 800f // starts at 100 base score.
        val timeBias = gameTimeSec / 220f
        val targetDiff = (1.0f + scoreBias + timeBias).coerceIn(0.70f, 1.70f)
        difficultyLevel += (targetDiff - difficultyLevel) * dt * 0.15f // gradual interpolation for smoothness

        // Survival coins reward trigger: every 8 seconds of safe slithering, reward coins
        if (gameTimeSec - lastSurvivalCoinRewardSec >= 8f) {
            lastSurvivalCoinRewardSec = gameTimeSec
            // Base reward is 5 gold stars, multiplied by Coin Multiplier permanent upgrade
            val coinReward = (5 * statCoinMultiplierLevel)
            playerCoinsCollected += coinReward
            
            // Spawn fancy gold coin fountain drifting up above player's head for instant reward verification
            for (i in 0 until 5) {
                activeParticles.add(
                    GameParticle(
                        x = playerHeadX + (RandomHolder.nextFloat() - 0.5f) * 35f,
                        y = playerHeadY + (RandomHolder.nextFloat() - 0.5f) * 35f,
                        vx = (RandomHolder.nextFloat() - 0.5f) * 60f,
                        vy = -100f - RandomHolder.nextFloat() * 50f, // float upwards
                        color = Color(0xFFFFD700), // glittering gold
                        size = 4f + RandomHolder.nextFloat() * 4f,
                        alpha = 1.0f,
                        maxLife = 0.9f,
                        currentLife = 0.9f
                    )
                )
            }
        }

        // 1. Process active power-ups ticks
        if (shieldTimeRemaining > 0f) shieldTimeRemaining = max(0f, shieldTimeRemaining - dt)
        if (magnetTimeRemaining > 0f) magnetTimeRemaining = max(0f, magnetTimeRemaining - dt)
        if (multiplierTimeRemaining > 0f) multiplierTimeRemaining = max(0f, multiplierTimeRemaining - dt)
        if (speedBoostTimeRemaining > 0f) speedBoostTimeRemaining = max(0f, speedBoostTimeRemaining - dt)
        if (stunTimeRemaining > 0f) stunTimeRemaining = max(0f, stunTimeRemaining - dt)
        if (coinRushTimeRemaining > 0f) {
            coinRushTimeRemaining = max(0f, coinRushTimeRemaining - dt)
            // Spawn gold star food near player occasionally
            if (RandomHolder.nextFloat() < 0.15f) {
                val dist = 100f + RandomHolder.nextFloat() * 200f
                val ang = RandomHolder.nextFloat() * 2 * PI.toFloat()
                spawnFoodRandomly(
                    isFromDisintegration = false,
                    fixedX = playerHeadX + cos(ang) * dist,
                    fixedY = playerHeadY + sin(ang) * dist
                )
            }
        }

        // Boost Energy Recharge / Consumption
        val modifierBaseSpeed = 160f + (statStartingSpeedLevel - 1) * 12f
        var currentBaseSpeed = if (isPlayerBoosting && boostEnergyLeft > 0f) {
            boostEnergyLeft = max(0f, boostEnergyLeft - dt * 0.25f) // deplete in 4 seconds of constant boost
            modifierBaseSpeed * 1.8f
        } else {
            isPlayerBoosting = false
            boostEnergyLeft = min(1.0f, boostEnergyLeft + dt * 0.08f) // recharge slowly (12 seconds to full)
            modifierBaseSpeed
        }

        // Apply SPEED_BOOST Powerup multiplier (short extreme speed burst!)
        if (speedBoostTimeRemaining > 0f) {
            currentBaseSpeed *= 1.9f
        }

        // 2. Move Player
        lastPlayerHeadX = playerHeadX
        lastPlayerHeadY = playerHeadY
        playerHeadX += cos(playerAngle) * currentBaseSpeed * dt
        playerHeadY += sin(playerAngle) * currentBaseSpeed * dt

        // Hard arena boundaries
        if (playerHeadX < 15f) playerHeadX = 15f
        if (playerHeadX > ARENA_WIDTH - 15f) playerHeadX = ARENA_WIDTH - 15f
        if (playerHeadY < 15f) playerHeadY = 15f
        if (playerHeadY > ARENA_HEIGHT - 15f) playerHeadY = ARENA_HEIGHT - 15f

        // Boost/Speed-Burst particles
        val isSpeeding = isPlayerBoosting || speedBoostTimeRemaining > 0f
        if (isSpeeding && RandomHolder.nextFloat() < 0.45f) {
            val tailEnd = playerSegments.lastOrNull() ?: GamePoint(playerHeadX, playerHeadY)
            val pColor = if (speedBoostTimeRemaining > 0f) Color(0xFFFF1D8F) else playerSkin.primaryColor
            activeParticles.add(
                GameParticle(
                    x = tailEnd.x,
                    y = tailEnd.y,
                    vx = -cos(playerAngle) * 90f + (RandomHolder.nextFloat() - 0.5f) * 45f,
                    vy = -sin(playerAngle) * 90f + (RandomHolder.nextFloat() - 0.5f) * 45f,
                    color = pColor,
                    size = 5f + RandomHolder.nextFloat() * 6f,
                    alpha = 1.0f,
                    maxLife = 0.8f,
                    currentLife = 0.8f
                )
            )
        }

        // Update player tail slither
        updatePlayerSegments()

        // 3. Spawning Foods & Powerups periodically
        if (activeFoods.size < 250) {
            spawnFoodRandomly(isFromDisintegration = false)
        }
        // Spawn more/fewer powerups depending on difficulty
        val powerupRate = 0.015f / difficultyLevel
        if (activePowerups.size < 6 && RandomHolder.nextFloat() < powerupRate * dt) {
            spawnPowerup()
        }

        // 4. Update and simulate Bot AI
        tickBots(dt)

        // 5. Update Particle fields
        val iterator = activeParticles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.currentLife -= dt
            if (p.currentLife <= 0f) {
                iterator.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.alpha = p.currentLife / p.maxLife
            }
        }

        // 6. Food Collisions (eating stars)
        checkFoodCollisions()

        // 7. Power-up Collisions
        checkPowerupCollisions()

        // 8. Head-to-Body crashes (Classic .io survival rules!)
        checkSurvivalCollisions()

        // 9. Update live leaderboard ratings
        updateLeaderboardRatings()
    }

    private fun spawnPowerup() {
        val px = 200f + (ARENA_WIDTH - 400f) * RandomHolder.nextFloat()
        val py = 200f + (ARENA_HEIGHT - 400f) * RandomHolder.nextFloat()
        val type = PowerupType.values()[RandomHolder.nextInt(PowerupType.values().size)]
        activePowerups.add(
            Powerup(
                id = powerupIdCounter++,
                x = px,
                y = py,
                type = type
            )
        )
    }

    private fun updatePlayerSegments() {
        if (playerSegments.isEmpty()) {
            playerSegments.add(GamePoint(playerHeadX, playerHeadY))
        }
        playerSegments[0].x = playerHeadX
        playerSegments[0].y = playerHeadY

        // Dynamic target size
        playerRadius = 24f + (playerScore / 180f)
        playerLength = 12 + (playerScore / SCORE_TO_LENGTH_RATIO).toInt()

        // Check buffer matching
        while (playerSegments.size < playerLength) {
            val last = playerSegments.lastOrNull() ?: GamePoint(playerHeadX, playerHeadY)
            playerSegments.add(GamePoint(last.x, last.y))
        }
        while (playerSegments.size > playerLength) {
            playerSegments.removeAt(playerSegments.size - 1)
        }

        // Drag follow segment
        val segmentSpacing = BASE_SEGMENT_SPACING * (playerRadius / 24f)
        for (i in 1 until playerSegments.size) {
            val prev = playerSegments[i - 1]
            val curr = playerSegments[i]
            val dx = prev.x - curr.x
            val dy = prev.y - curr.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist > segmentSpacing) {
                val angleToPrev = atan2(dy, dx)
                curr.x = prev.x - cos(angleToPrev) * segmentSpacing
                curr.y = prev.y - sin(angleToPrev) * segmentSpacing
            }
        }
    }

    private fun tickBots(dt: Float) {
        val activePlayerPt = GamePoint(playerHeadX, playerHeadY)

        for (bot in activeBots) {
            if (bot.isDead) continue

            // 0. Handle active stun mechanics
            if (bot.stunTimer > 0f) {
                bot.stunTimer = max(0f, bot.stunTimer - dt)
                // Emit frosty lavender crystal sparks occasionally
                if (RandomHolder.nextFloat() < 0.15f) {
                    activeParticles.add(
                        GameParticle(
                            x = bot.headX + (RandomHolder.nextFloat() - 0.5f) * bot.radius,
                            y = bot.headY + (RandomHolder.nextFloat() - 0.5f) * bot.radius,
                            vx = (RandomHolder.nextFloat() - 0.5f) * 15f,
                            vy = (RandomHolder.nextFloat() - 1f) * 20f, // drift slightly up
                            color = Color(0xFF7C4DFF), // stunning visual violet
                            size = 3f + RandomHolder.nextFloat() * 2f,
                            alpha = 0.9f,
                            maxLife = 0.6f,
                            currentLife = 0.6f
                        )
                    )
                }
                continue // Lock down completely: skip movement and decision loops!
            }

            bot.stateTimer += (dt * 1000).toLong()

            // 1. AI Decision logic periodically (every 500ms)
            if (bot.stateTimer > 400 + RandomHolder.nextInt(300)) {
                bot.stateTimer = 0
                val botHead = GamePoint(bot.headX, bot.headY)

                // Check player nearby and threatening
                val distToPlayer = botHead.distanceTo(activePlayerPt)
                val isPlayerBigger = playerScore > bot.score

                // Scanning range scales with gradual game difficulty level!
                val activeScanRange = 400f * difficultyLevel
                if (distToPlayer < activeScanRange) {
                    if (isPlayerBigger && shieldTimeRemaining <= 0f) {
                        // Flee from player
                        bot.state = BotState.FLEEING
                        val angleAway = atan2(bot.headY - playerHeadY, bot.headX - playerHeadX)
                        bot.targetX = bot.headX + cos(angleAway) * 600f
                        bot.targetY = bot.headY + sin(angleAway) * 600f
                        bot.isBoosting = RandomHolder.nextFloat() < (0.4f * difficultyLevel).coerceAtMost(0.8f)
                    } else if (!isPlayerBigger) {
                        // Chase player
                        bot.state = BotState.CHASING_PLAYER
                        bot.targetX = playerHeadX
                        bot.targetY = playerHeadY
                        bot.isBoosting = RandomHolder.nextFloat() < (0.25f * difficultyLevel).coerceAtMost(0.7f)
                    }
                } else {
                    // Search near star foods
                    var closestFood: StarFood? = null
                    var minDist = 350f
                    for (food in activeFoods) {
                        val d = botHead.distanceTo(GamePoint(food.x, food.y))
                        if (d < minDist) {
                            minDist = d
                            closestFood = food
                        }
                    }

                    if (closestFood != null) {
                        bot.state = BotState.CHASING_FOOD
                        bot.targetX = closestFood.x
                        bot.targetY = closestFood.y
                        bot.isBoosting = false
                    } else {
                        // Just slither around randomly
                        bot.state = BotState.WANDERING
                        val wanderAngle = bot.angle + (RandomHolder.nextFloat() - 0.5f) * 1.5f
                        bot.targetX = bot.headX + cos(wanderAngle) * 400f
                        bot.targetY = bot.headY + sin(wanderAngle) * 400f
                        bot.isBoosting = false
                    }
                }
            }

            // 2. Steer towards TARGET smoothly
            val dy = bot.targetY - bot.headY
            val dx = bot.targetX - bot.headX
            val targetAngle = atan2(dy, dx)

            var diff = targetAngle - bot.angle
            while (diff < -PI) diff += 2 * PI.toFloat()
            while (diff > PI) diff -= 2 * PI.toFloat()

            // Turn limit (rads per sec)
            val maxTurnRad = 4.2f * dt
            if (abs(diff) < maxTurnRad) {
                bot.angle = targetAngle
            } else {
                bot.angle += sign(diff) * maxTurnRad
            }

            // Move bot
            // Base bot speed scales with dynamic difficultyLevel!
            val baseBotSpeed = (135f + (bot.id.hashCode() % 30)) * difficultyLevel
            val currentBotSpeed = if (bot.isBoosting) baseBotSpeed * 1.7f else baseBotSpeed
            bot.headX += cos(bot.angle) * currentBotSpeed * dt
            bot.headY += sin(bot.angle) * currentBotSpeed * dt

            // Check boundaries
            if (bot.headX < 15f) { bot.headX = 15f; bot.angle = 0f }
            if (bot.headX > ARENA_WIDTH - 15f) { bot.headX = ARENA_WIDTH - 15f; bot.angle = PI.toFloat() }
            if (bot.headY < 15f) { bot.headY = 15f; bot.angle = PI.toFloat() / 2 }
            if (bot.headY > ARENA_HEIGHT - 15f) { bot.headY = ARENA_HEIGHT - 15f; bot.angle = -PI.toFloat() / 2 }

            // Grow bot length and radius depending on their score
            bot.radius = 16f + (bot.score / 130f)
            bot.length = 8 + (bot.score / SCORE_TO_LENGTH_RATIO).toInt()

            // Update body segment slithers
            val spacing = BASE_SEGMENT_SPACING * (bot.radius / 22f)
            bot.updateSegments(spacing)

            // Emit boost particles for cool visuals
            if (bot.isBoosting && RandomHolder.nextFloat() < 0.2f) {
                val tailEnd = bot.segments.lastOrNull() ?: GamePoint(bot.headX, bot.headY)
                activeParticles.add(
                    GameParticle(
                        x = tailEnd.x,
                        y = tailEnd.y,
                        vx = -cos(bot.angle) * 70f + (RandomHolder.nextFloat() - 0.5f) * 30f,
                        vy = -sin(bot.angle) * 70f + (RandomHolder.nextFloat() - 0.5f) * 30f,
                        color = bot.colorPrimary,
                        size = 4f + RandomHolder.nextFloat() * 5f,
                        alpha = 0.8f,
                        maxLife = 0.6f,
                        currentLife = 0.6f
                    )
                )
            }
        }
    }

    private fun checkFoodCollisions() {
        val playerHead = GamePoint(playerHeadX, playerHeadY)
        val foodMagnetRadius = 45f + (statMagnetRangeLevel - 1) * 12f + (if (magnetTimeRemaining > 0f) 120f else 0f)

        val foodIterator = activeFoods.iterator()
        while (foodIterator.hasNext()) {
            val food = foodIterator.next()
            val foodPt = GamePoint(food.x, food.y)

            // Double check if food is within eating range or attraction range
            val dist = playerHead.distanceTo(foodPt)

            // Magnet effect: suck food towards player head if within magnet field
            if (dist < foodMagnetRadius && dist > playerRadius) {
                val angleToHead = atan2(playerHeadY - food.y, playerHeadX - food.x)
                // Move food toward head rapidly
                val pullSpeed = 480f
                val dx = cos(angleToHead) * pullSpeed * 0.016f // simulate fixed frame rate pull
                val dy = sin(angleToHead) * pullSpeed * 0.016f
                activeFoods[activeFoods.indexOf(food)] = food.copy(x = food.x + dx, y = food.y + dy)
                continue
            }

            // Direct eating contact
            if (dist < playerRadius + 8f) {
                foodIterator.remove()

                // Calculate points rewards
                var bonusScale = if (multiplierTimeRemaining > 0f) 2.0f else 1.0f
                val sizeIncrease = food.points * bonusScale
                playerScore += sizeIncrease

                // Gain coins from golden stars or disintegrations
                if (food.isGolden) {
                    val doubleChance = (statCoinMultiplierLevel - 1) * 0.15f
                    val baseCoins = 5
                    val awardedCoins = if (RandomHolder.nextFloat() < doubleChance) baseCoins * 2 else baseCoins
                    playerCoinsCollected += awardedCoins
                } else if (food.isFromDisintegration) {
                    // Small chance for a coin
                    if (RandomHolder.nextFloat() < 0.2f) {
                        playerCoinsCollected += 1
                    }
                }

                // Small colorful score pop particles
                for (a in 0 until 4) {
                    activeParticles.add(
                        GameParticle(
                            x = food.x,
                            y = food.y,
                            vx = (RandomHolder.nextFloat() - 0.5f) * 120f,
                            vy = (RandomHolder.nextFloat() - 0.5f) * 120f,
                            color = food.color,
                            size = 3f + RandomHolder.nextFloat() * 4f,
                            alpha = 1.0f,
                            maxLife = 0.5f,
                            currentLife = 0.5f
                        )
                    )
                }
                continue
            }

            // Bot collisions: let bots eat food too!
            for (bot in activeBots) {
                if (bot.isDead) continue
                val botHead = GamePoint(bot.headX, bot.headY)
                val d = botHead.distanceTo(foodPt)
                if (d < bot.radius + 8f) {
                    foodIterator.remove()
                    bot.score += food.points
                    // Spawn simple tiny particles
                    if (RandomHolder.nextFloat() < 0.15f) {
                        activeParticles.add(
                            GameParticle(
                                x = food.x,
                                y = food.y,
                                vx = (RandomHolder.nextFloat() - 0.5f) * 80f,
                                vy = (RandomHolder.nextFloat() - 0.5f) * 80f,
                                color = food.color,
                                size = 2f + RandomHolder.nextFloat() * 3f,
                                alpha = 0.8f,
                                maxLife = 0.4f,
                                currentLife = 0.4f
                            )
                        )
                    }
                    break
                }
            }
        }
    }

    private fun checkPowerupCollisions() {
        val playerHead = GamePoint(playerHeadX, playerHeadY)
        val powerupIterator = activePowerups.iterator()
        while (powerupIterator.hasNext()) {
            val powerup = powerupIterator.next()
            val dist = playerHead.distanceTo(GamePoint(powerup.x, powerup.y))
            if (dist < playerRadius + powerup.radius) {
                powerupIterator.remove()

                // Trigger item powerup durations (10 seconds)
                when (powerup.type) {
                    PowerupType.SHIELD -> shieldTimeRemaining = 10f
                    PowerupType.MAGNET -> magnetTimeRemaining = 10f
                    PowerupType.MULTIPLIER -> multiplierTimeRemaining = 10f
                    PowerupType.COIN_RUSH -> coinRushTimeRemaining = 8f
                    PowerupType.SPEED_BOOST -> speedBoostTimeRemaining = 6f
                    PowerupType.STUN_PULSE -> {
                        stunTimeRemaining = 4f
                        // Stun all active bots within 650px radius
                        for (bot in activeBots) {
                            if (!bot.isDead) {
                                val dDist = playerHead.distanceTo(GamePoint(bot.headX, bot.headY))
                                if (dDist < 650f) {
                                    bot.stunTimer = 5.0f // freeze them block locked for 5 seconds
                                }
                            }
                        }
                        // Spawn custom expanding concentric shockwave of stunning purple sparks
                        for (i in 0 until 30) {
                            val ang = i * (360f / 30f) * PI.toFloat() / 180f
                            val speedVal = 260f
                            activeParticles.add(
                                GameParticle(
                                    x = playerHeadX,
                                    y = playerHeadY,
                                    vx = cos(ang) * speedVal,
                                    vy = sin(ang) * speedVal,
                                    color = Color(0xFF7C4DFF), // stunning visual violet
                                    size = 7f + RandomHolder.nextFloat() * 4f,
                                    alpha = 1.0f,
                                    maxLife = 0.5f,
                                    currentLife = 0.5f
                                )
                            )
                        }
                    }
                }

                // Sparkly visual celebration!
                val color = when (powerup.type) {
                    PowerupType.SHIELD -> Color(0xFF00E5FF)
                    PowerupType.MAGNET -> Color(0xFFFFEA00)
                    PowerupType.MULTIPLIER -> Color(0xFFFF1744)
                    PowerupType.COIN_RUSH -> Color(0xFF00FF00)
                    PowerupType.SPEED_BOOST -> Color(0xFFFF1D8F)
                    PowerupType.STUN_PULSE -> Color(0xFF7C4DFF)
                }
                for (a in 0 until 18) {
                    val ang = (a * 20) * PI.toFloat() / 180f
                    val sp = 90f + RandomHolder.nextFloat() * 70f
                    activeParticles.add(
                        GameParticle(
                            x = powerup.x,
                            y = powerup.y,
                            vx = cos(ang) * sp,
                            vy = sin(ang) * sp,
                            color = color,
                            size = 5f + RandomHolder.nextFloat() * 5f,
                            alpha = 1.0f,
                            maxLife = 1.0f,
                            currentLife = 1.0f
                        )
                    )
                }
            }
        }
    }

    private fun checkSurvivalCollisions() {
        val playerHead = GamePoint(playerHeadX, playerHeadY)

        // Bot head-to-body collisions
        for (bot in activeBots) {
            if (bot.isDead) continue

            val botHead = GamePoint(bot.headX, bot.headY)

            // 1. Did player's head run into this bot's body segments?
            if (shieldTimeRemaining <= 0f) {
                // Ignore the very first couple segments (too close to head)
                for (i in 2 until bot.segments.size) {
                    val segment = bot.segments[i]
                    val d = playerHead.distanceTo(segment)
                    if (d < playerRadius + bot.radius * 0.8f) {
                        // Player crashed and died!
                        handlePlayerDeath()
                        return
                    }
                }
            }

            // 2. Did this bot's head run into player's body segments?
            for (i in 2 until playerSegments.size) {
                val pSegment = playerSegments[i]
                val d = botHead.distanceTo(pSegment)
                if (d < bot.radius + playerRadius * 0.8f) {
                    // Bot crashed into player and died!
                    disintegrateBot(bot)
                    break
                }
            }

            // 3. Did this bot's head run into ANOTHER bot's body segments?
            for (otherBot in activeBots) {
                if (otherBot.id == bot.id || otherBot.isDead) continue
                for (j in 2 until otherBot.segments.size) {
                    val otherSegment = otherBot.segments[j]
                    val d = botHead.distanceTo(otherSegment)
                    if (d < bot.radius + otherBot.radius * 0.8f) {
                        disintegrateBot(bot)
                        break
                    }
                }
                if (bot.isDead) break
            }

            // 4. Head-to-Head collision: larger eats smaller!
            if (!bot.isDead) {
                val dHeads = playerHead.distanceTo(botHead)
                if (dHeads < playerRadius + bot.radius) {
                    if (playerRadius > bot.radius && shieldTimeRemaining > 0f) {
                        // Invincible, eat bot!
                        disintegrateBot(bot)
                    } else if (playerRadius > bot.radius * 1.05f) {
                        // Player eats bot
                        playerScore += bot.score * 0.35f
                        disintegrateBot(bot)
                    } else if (bot.radius > playerRadius * 1.05f && shieldTimeRemaining <= 0f) {
                        // Bot eats player!
                        handlePlayerDeath()
                        return
                    }
                }
            }
        }

        // Clean up dead bots and replace them dynamically based on difficulty
        val mIterator = activeBots.iterator()
        while (mIterator.hasNext()) {
            val bot = mIterator.next()
            if (bot.isDead) {
                mIterator.remove()
            }
        }
        
        // Target bot count scales with dynamic difficultyLevel: if doing exceptionally well, increase up to 16. If struggling, reduce to 8.
        val targetBotCount = (12f * difficultyLevel).toInt().coerceIn(8, 16)
        while (activeBots.size < targetBotCount) {
            spawnBotReplacement()
        }
    }

    private fun handlePlayerDeath() {
        // Player disintegrates beautifully!
        for (p in playerSegments) {
            // Spawn delicious cosmic food particles at their segments
            for (f in 0 until 2) {
                spawnFoodRandomly(
                    isFromDisintegration = true,
                    fixedX = p.x + (RandomHolder.nextFloat() - 0.5f) * 20f,
                    fixedY = p.y + (RandomHolder.nextFloat() - 0.5f) * 20f
                )
            }
        }
        // Spawn death star bursts
        for (i in 0 until 45) {
            val ang = i * (360f / 45f) * PI.toFloat() / 180f
            val sp = 120f + RandomHolder.nextFloat() * 150f
            activeParticles.add(
                GameParticle(
                    x = playerHeadX,
                    y = playerHeadY,
                    vx = cos(ang) * sp,
                    vy = sin(ang) * sp,
                    color = Color(0xFFFF1744),
                    size = 6f + RandomHolder.nextFloat() * 7f,
                    alpha = 1.0f,
                    maxLife = 1.2f,
                    currentLife = 1.2f
                )
            )
        }
        playerScore = 0f
    }

    private fun disintegrateBot(bot: BotSerpent) {
        bot.isDead = true
        // Turn segments into tasty energy food
        for (p in bot.segments) {
            for (f in 0 until 2) {
                spawnFoodRandomly(
                    isFromDisintegration = true,
                    fixedX = p.x + (RandomHolder.nextFloat() - 0.5f) * 16f,
                    fixedY = p.y + (RandomHolder.nextFloat() - 0.5f) * 16f
                )
            }
        }
        // Burst sound-wave particle outline
        for (i in 0 until 18) {
            val ang = i * 20f * PI.toFloat() / 180f
            val sp = 80f + RandomHolder.nextFloat() * 80f
            activeParticles.add(
                GameParticle(
                    x = bot.headX,
                    y = bot.headY,
                    vx = cos(ang) * sp,
                    vy = sin(ang) * sp,
                    color = bot.colorPrimary,
                    size = 4f + RandomHolder.nextFloat() * 5f,
                    alpha = 1.0f,
                    maxLife = 0.8f,
                    currentLife = 0.8f
                )
            )
        }
    }

    private fun spawnBotReplacement() {
        val botNames = listOf(
            "StarSlinger", "VortexViper", "ZodiacQueen", "HyperSerpent", "SolarGlider",
            "NovaStalker", "GalaxyPhantom", "PulsarProwler", "DracoLord", "OmegaTail"
        )
        val name = botNames[RandomHolder.nextInt(botNames.size)]
        val bx = 100f + (ARENA_WIDTH - 200f) * RandomHolder.nextFloat()
        val by = 100f + (ARENA_HEIGHT - 200f) * RandomHolder.nextFloat()
        // Do not spawn on top of screens!
        val scoreVal = 70f + RandomHolder.nextFloat() * 150f
        val lengthVal = 10 + (scoreVal / SCORE_TO_LENGTH_RATIO).toInt()
        val colorPrimary = lerpColor(Color(0xFFFF00CC), Color(0xFFFF9100), RandomHolder.nextFloat())
        val colorSecondary = lerpColor(Color(0xFF00FFCC), Color(0xFFD500F9), RandomHolder.nextFloat())

        val bot = BotSerpent(
            id = "bot_repl_${RandomHolder.nextInt(10000)}",
            name = name,
            headX = bx,
            headY = by,
            angle = RandomHolder.nextFloat() * 2 * PI.toFloat(),
            length = lengthVal,
            originalLength = lengthVal,
            score = scoreVal,
            radius = 16f + (scoreVal / 130f),
            colorPrimary = colorPrimary,
            colorSecondary = colorSecondary
        )
        bot.updateSegments(BASE_SEGMENT_SPACING)
        activeBots.add(bot)
    }

    private fun updateLeaderboardRatings() {
        val list = ArrayList<Pair<String, Int>>()
        list.add(Pair("You (AeroDrake)", playerScore.toInt()))
        for (bot in activeBots) {
            if (!bot.isDead) {
                list.add(Pair(bot.name, bot.score.toInt()))
            }
        }
        // Sort descending
        list.sortByDescending { it.second }
        totalLeaderboard = list
    }
}

// Simple deterministic random holder to avoid large allocations
object RandomHolder {
    private var seed = System.currentTimeMillis()
    fun nextFloat(): Float {
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        return (seed % 10000) / 10000f
    }
    fun nextInt(bound: Int): Int {
        if (bound <= 0) return 0
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        return (seed % bound).toInt()
    }
}
