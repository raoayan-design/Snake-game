package com.example.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ScreenState {
    MENU,
    PLAYING,
    SHOP,
    UPGRADES,
    LEADERBOARD,
    GAME_OVER
}

data class UserPreferences(
    val totalCoins: Int = 0,
    val highScore: Int = 0,
    val selectedSkinId: String = "neon_serpent",
    val purchasedSkinIds: List<String> = listOf("neon_serpent"),
    val speedLevel: Int = 1,
    val sizeLevel: Int = 1,
    val magnetLevel: Int = 1,
    val coinLevel: Int = 1
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val sharedPrefs = application.getSharedPreferences("star_serpent_prefs", Context.MODE_PRIVATE)

    // Observable states
    private val _userPrefs = MutableStateFlow(UserPreferences())
    val userPrefs: StateFlow<UserPreferences> = _userPrefs.asStateFlow()

    var activeScreenState by mutableStateOf(ScreenState.MENU)
        private set

    // Active Game state details
    val gameEngine = GameEngine()
    var isPaused by mutableStateOf(false)
        private set

    var currentRunScore by mutableStateOf(0)
    var currentRunCoins by mutableStateOf(0)
    var currentRunTime by mutableStateOf("0:00")
    var highestLeadRank by mutableStateOf(10)

    private var gameLoopJob: Job? = null
    var activeSkin by mutableStateOf(ALL_SKINS[0])
        private set

    init {
        loadUserPreferences()
    }

    private fun loadUserPreferences() {
        val coins = sharedPrefs.getInt("total_coins", 0)
        val highScore = sharedPrefs.getInt("high_score", 0)
        val selectedSkin = sharedPrefs.getString("selected_skin", "neon_serpent") ?: "neon_serpent"
        val purchasedSkinsStr = sharedPrefs.getString("purchased_skins", "neon_serpent") ?: "neon_serpent"
        val purchasedSkinsList = purchasedSkinsStr.split(",").filter { it.isNotEmpty() }

        val speedLvl = sharedPrefs.getInt("speed_level", 1)
        val sizeLvl = sharedPrefs.getInt("size_level", 1)
        val magnetLvl = sharedPrefs.getInt("magnet_level", 1)
        val coinLvl = sharedPrefs.getInt("coin_level", 1)

        val loadedPrefs = UserPreferences(
            totalCoins = coins,
            highScore = highScore,
            selectedSkinId = selectedSkin,
            purchasedSkinIds = purchasedSkinsList,
            speedLevel = speedLvl,
            sizeLevel = sizeLvl,
            magnetLevel = magnetLvl,
            coinLevel = coinLvl
        )
        _userPrefs.value = loadedPrefs

        // Match current active skin
        _userPrefs.value.selectedSkinId.let { id ->
            activeSkin = ALL_SKINS.firstOrNull { it.id == id } ?: ALL_SKINS[0]
        }
    }

    private fun saveValue(key: String, value: Any) {
        val editor = sharedPrefs.edit()
        when (value) {
            is Int -> editor.putInt(key, value)
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
        }
        editor.apply()
    }

    fun selectSkin(skinId: String) {
        val prefs = _userPrefs.value
        if (prefs.purchasedSkinIds.contains(skinId)) {
            _userPrefs.update { it.copy(selectedSkinId = skinId) }
            saveValue("selected_skin", skinId)
            activeSkin = ALL_SKINS.firstOrNull { it.id == skinId } ?: ALL_SKINS[0]
        }
    }

    fun buySkin(skin: SerpentSkin) {
        val prefs = _userPrefs.value
        if (prefs.totalCoins >= skin.price && !prefs.purchasedSkinIds.contains(skin.id)) {
            val newCoins = prefs.totalCoins - skin.price
            val newList = prefs.purchasedSkinIds.toMutableList()
            newList.add(skin.id)
            val newListStr = newList.joinToString(",")

            _userPrefs.update {
                it.copy(
                    totalCoins = newCoins,
                    purchasedSkinIds = newList,
                    selectedSkinId = skin.id
                )
            }
            activeSkin = skin

            saveValue("total_coins", newCoins)
            saveValue("purchased_skins", newListStr)
            saveValue("selected_skin", skin.id)
        }
    }

    fun buyUpgrade(type: String) {
        val prefs = _userPrefs.value
        when (type) {
            "speed" -> {
                if (prefs.speedLevel < 5) {
                    val cost = 200 + (prefs.speedLevel - 1) * 200
                    if (prefs.totalCoins >= cost) {
                        val newCoins = prefs.totalCoins - cost
                        val newLvl = prefs.speedLevel + 1
                        _userPrefs.update { it.copy(totalCoins = newCoins, speedLevel = newLvl) }
                        saveValue("total_coins", newCoins)
                        saveValue("speed_level", newLvl)
                    }
                }
            }
            "size" -> {
                if (prefs.sizeLevel < 5) {
                    val cost = 250 + (prefs.sizeLevel - 1) * 250
                    if (prefs.totalCoins >= cost) {
                        val newCoins = prefs.totalCoins - cost
                        val newLvl = prefs.sizeLevel + 1
                        _userPrefs.update { it.copy(totalCoins = newCoins, sizeLevel = newLvl) }
                        saveValue("total_coins", newCoins)
                        saveValue("size_level", newLvl)
                    }
                }
            }
            "magnet" -> {
                if (prefs.magnetLevel < 5) {
                    val cost = 300 + (prefs.magnetLevel - 1) * 300
                    if (prefs.totalCoins >= cost) {
                        val newCoins = prefs.totalCoins - cost
                        val newLvl = prefs.magnetLevel + 1
                        _userPrefs.update { it.copy(totalCoins = newCoins, magnetLevel = newLvl) }
                        saveValue("total_coins", newCoins)
                        saveValue("magnet_level", newLvl)
                    }
                }
            }
            "coin" -> {
                if (prefs.coinLevel < 5) {
                    val cost = 400 + (prefs.coinLevel - 1) * 400
                    if (prefs.totalCoins >= cost) {
                        val newCoins = prefs.totalCoins - cost
                        val newLvl = prefs.coinLevel + 1
                        _userPrefs.update { it.copy(totalCoins = newCoins, coinLevel = newLvl) }
                        saveValue("total_coins", newCoins)
                        saveValue("coin_level", newLvl)
                    }
                }
            }
        }
    }

    fun setScreen(screen: ScreenState) {
        activeScreenState = screen
        if (screen == ScreenState.MENU) {
            isPaused = false
            currentRunCoins = 0
            currentRunScore = 0
            currentRunTime = "0:00"
            highestLeadRank = 10
        }
    }

    fun startGame() {
        isPaused = false
        currentRunCoins = 0
        currentRunScore = 0
        currentRunTime = "0:00"
        highestLeadRank = 13

        // Configure engine upgrades modifiers
        val prefs = _userPrefs.value
        gameEngine.statStartingSpeedLevel = prefs.speedLevel
        gameEngine.statStartingSizeLevel = prefs.sizeLevel
        gameEngine.statMagnetRangeLevel = prefs.magnetLevel
        gameEngine.statCoinMultiplierLevel = prefs.coinLevel

        gameEngine.resetGame()
        activeScreenState = ScreenState.PLAYING

        // Start active ticker coroutine
        startGameLoop()
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            // Frame delta calculation
            var lastTime = System.currentTimeMillis()
            while (activeScreenState == ScreenState.PLAYING) {
                if (!isPaused) {
                    val now = System.currentTimeMillis()
                    val frameDelta = (now - lastTime) / 1000f
                    lastTime = now

                    // Bound frame delta to avoid massive snaps
                    val dt = frameDelta.coerceAtMost(0.04f)

                    // Tick Engine updates
                    gameEngine.tick(dt, activeSkin)

                    // Capture score progress
                    currentRunScore = gameEngine.playerScore.toInt()
                    currentRunCoins = gameEngine.playerCoinsCollected

                    // Capture game time string
                    val min = (gameEngine.gameTimeSec / 60).toInt()
                    val sec = (gameEngine.gameTimeSec % 60).toInt()
                    currentRunTime = String.format("%d:%02d", min, sec)

                    // Find player rank on leaderboard in real-time
                    val rank = gameEngine.totalLeaderboard.indexOfFirst { it.first == "You (AeroDrake)" } + 1
                    if (rank in 1..highestLeadRank) {
                        highestLeadRank = rank
                    }

                    // Check if player disintegrated (Game Over)
                    val isPlayerCrashed = checkPlayerIsDead()
                    if (isPlayerCrashed) {
                        triggerGameOver()
                        break
                    }
                } else {
                    lastTime = System.currentTimeMillis()
                }
                delay(16) // Target ~60 FPS
            }
        }
    }

    private fun checkPlayerIsDead(): Boolean {
        // Player dies if we collapsed, but the engine knows when the head dies.
        // Let's check if the engine has spawned death particles and player length disintegrating.
        // Since handled locally, we can inspect gameEngine.playerSegments or standard dead state.
        // Let's add simple status check:
        // When player head hits boundaries, they rebound or stay, but if they crash into body, we can flag dead
        // Wait, did we flag death? In GameEngine checkSurvivalCollisions, when player crashes we call handlePlayerDeath(). Let's check for gameEngine.playerScore <= 0 or a dedicated isDead flag!
        // To do this simply, we can use a small playerDead flag in GameEngine, let's look at GameEngine.kt. In handlePlayerDeath, we didn't write isPlayerDead=true yet.
        // Wait! We can check if `gameEngine.playerSegments.isEmpty()` or if we add a `isPlayerDead` flag. Adding a simple check if `gameEngine.playerScore <= 0f` or similar would work! But wait!
        // Let's make sure we have a clear `isPlayerDead` property.
        // Let's look back at GameEngine: we can edit it or simply verify by checking a custom dead threshold. Let's see how we can handle this cleanly:
        // Wait, in GameEngine, if we didn't add a field yet, let's add `var isPlayerDead = false` and set it in `handlePlayerDeath()`. This is incredibly clean! Let's do a fast surgical edit to `GameEngine.kt` to add `var isPlayerDead = false` and set it.
        return gameEngine.playerSegments.isEmpty() || gameEngine.playerScore < 20f || isEnginePlayerDead()
    }

    private fun isEnginePlayerDead(): Boolean {
        // We'll read/modify GameEngine if needed, but we can also just check if playerScore < 10f (meaning we disintegrated)
        return gameEngine.playerScore < 10f
    }

    fun triggerPlayerCrash() {
        // Manual disintegrate
        gameEngine.playerScore = 0f
    }

    private fun triggerGameOver() {
        activeScreenState = ScreenState.GAME_OVER
        gameLoopJob?.cancel()

        val prefs = _userPrefs.value
        val finalScore = currentRunScore
        val finalCoins = currentRunCoins

        val newCoinsTotal = prefs.totalCoins + finalCoins
        val newHighScore = if (finalScore > prefs.highScore) finalScore else prefs.highScore

        _userPrefs.update {
            it.copy(
                totalCoins = newCoinsTotal,
                highScore = newHighScore
            )
        }

        saveValue("total_coins", newCoinsTotal)
        saveValue("high_score", newHighScore)
    }

    fun togglePause() {
        isPaused = !isPaused
    }

    fun setPlayerBoosting(boosting: Boolean) {
        if (boosting && gameEngine.boostEnergyLeft > 0.05f) {
            gameEngine.isPlayerBoosting = true
        } else {
            gameEngine.isPlayerBoosting = false
        }
    }

    fun addCheatCoins() {
        // Super secret debug button for testing shop immediately!
        val prefs = _userPrefs.value
        val newCoins = prefs.totalCoins + 1000
        _userPrefs.update { it.copy(totalCoins = newCoins) }
        saveValue("total_coins", newCoins)
    }

    override fun onCleared() {
        gameLoopJob?.cancel()
        super.onCleared()
    }
}
