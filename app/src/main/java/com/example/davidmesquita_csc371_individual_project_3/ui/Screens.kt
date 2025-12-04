package com.example.davidmesquita_csc371_individual_project_3.ui

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.davidmesquita_csc371_individual_project_3.AllGames
import com.example.davidmesquita_csc371_individual_project_3.ChildAccount
import com.example.davidmesquita_csc371_individual_project_3.CommandType
import com.example.davidmesquita_csc371_individual_project_3.DatabaseProvider
import com.example.davidmesquita_csc371_individual_project_3.GameProgressEntry
import com.example.davidmesquita_csc371_individual_project_3.ParentAccount
import com.example.davidmesquita_csc371_individual_project_3.R
import com.example.davidmesquita_csc371_individual_project_3.gamesForLevel
import com.example.davidmesquita_csc371_individual_project_3.loadProgressForChild
import com.example.davidmesquita_csc371_individual_project_3.logGameProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Screens

sealed class Screen {
    object RoleSelect : Screen()
    object ParentAuth : Screen()
    data class ParentHome(val parentId: String) : Screen()
    data class ParentChildReport(val parentId: String, val childId: String) : Screen()
    object KidAuth : Screen()
    data class KidHome(val childId: String) : Screen()
    data class LevelSelect(val childId: String) : Screen()
    data class GameSelect(val childId: String, val level: Int) : Screen()
    data class GamePlay(val childId: String, val gameId: String) : Screen()
}

// Root app screen

@Composable
fun AppScreen(
    context: Context,
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    currentParentId: String?,
    onParentChanged: (String?) -> Unit,
    currentChildId: String?,
    onChildChanged: (String?) -> Unit
) {
    when (currentScreen) {
        is Screen.RoleSelect -> RoleSelectScreen(onNavigate)
        is Screen.ParentAuth -> ParentAuthScreen(context, onNavigate, onParentChanged)
        is Screen.ParentHome -> ParentHomeScreen(
            context = context,
            parentId = currentScreen.parentId,
            onNavigate = onNavigate,
            onChildSelected = { childId ->
                onChildChanged(childId)
                onNavigate(Screen.ParentChildReport(currentScreen.parentId, childId))
            }
        )
        is Screen.ParentChildReport -> ParentChildReportScreen(
            context = context,
            childId = currentScreen.childId,
            onBack = { onNavigate(Screen.ParentHome(currentScreen.parentId)) }
        )
        is Screen.KidAuth -> KidAuthScreen(context, onNavigate, onChildChanged)
        is Screen.KidHome -> KidHomeScreen(
            childId = currentScreen.childId,
            onNavigate = onNavigate
        )
        is Screen.LevelSelect -> LevelSelectScreen(
            childId = currentScreen.childId,
            onNavigate = onNavigate
        )
        is Screen.GameSelect -> GameSelectScreen(
            childId = currentScreen.childId,
            level = currentScreen.level,
            onNavigate = onNavigate
        )
        is Screen.GamePlay -> GameScreen(
            context = context,
            childId = currentScreen.childId,
            gameId = currentScreen.gameId,
            onBackToLevel = {
                val game = AllGames.first { it.id == currentScreen.gameId }
                onNavigate(Screen.GameSelect(currentScreen.childId, game.level))
            },
            onGoToGame = { nextId ->
                onNavigate(Screen.GamePlay(currentScreen.childId, nextId))
            },
            onCompletedAll = {
                onNavigate(Screen.KidHome(currentScreen.childId))
            }
        )
    }
}

// role select

@Composable
fun RoleSelectScreen(onNavigate: (Screen) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_logo),
            contentDescription = "Logo",
            modifier = Modifier.size(120.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Code Critters",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = { onNavigate(Screen.ParentAuth) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("I am a Parent")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onNavigate(Screen.KidAuth) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("I am a Kid")
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            "Parents manage accounts and see reports.\nKids play learning games.",
            textAlign = TextAlign.Center
        )
    }
}

// parent auth

@Composable
fun ParentAuthScreen(
    context: Context,
    onNavigate: (Screen) -> Unit,
    onParentChanged: (String?) -> Unit
) {
    var isLogin by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val db = remember { DatabaseProvider.getDatabase(context) }
    var parents by remember { mutableStateOf<List<ParentAccount>>(emptyList()) }
    LaunchedEffect(Unit) {
        parents = db.parentDao().getAllParents()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = if (isLogin) "Parent Login" else "Parent Registration",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row {
            TextButton(onClick = { isLogin = true }) { Text("Login") }
            TextButton(onClick = { isLogin = false }) { Text("Register") }
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (!isLogin) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation()
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = showPassword,
                onCheckedChange = { showPassword = it }
            )
            Text("Show password")
        }
        Spacer(Modifier.height(16.dp))
        error?.let {
            Text(it, color = Color.Red)
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = {
                if (isLogin) {
                    val parent = db.parentDao()
                        .getParentByEmailAndPassword(email.trim(), password)
                    if (parent != null) {
                        onParentChanged(parent.id)
                        onNavigate(Screen.ParentHome(parent.id))
                    } else {
                        error = "Invalid email or password"
                    }
                } else {
                    if (name.isBlank() || email.isBlank() || password.isBlank()) {
                        error = "All fields required"
                    } else {
                        val newParent = ParentAccount(
                            name = name.trim(),
                            email = email.trim(),
                            password = password
                        )
                        db.parentDao().insertParent(newParent)
                        parents = db.parentDao().getAllParents()
                        onParentChanged(newParent.id)
                        onNavigate(Screen.ParentHome(newParent.id))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLogin) "Login" else "Register")
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = { onNavigate(Screen.RoleSelect); onParentChanged(null) }) {
            Text("Back")
        }
    }
}

// parent home + kid list

@Composable
fun ParentHomeScreen(
    context: Context,
    parentId: String,
    onNavigate: (Screen) -> Unit,
    onChildSelected: (String) -> Unit
) {
    val db = remember { DatabaseProvider.getDatabase(context) }
    var kids by remember { mutableStateOf<List<ChildAccount>>(emptyList()) }

    LaunchedEffect(parentId) {
        kids = db.childDao().getChildrenForParent(parentId)
    }
    val ctx = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("Parent Home", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Your children:", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (kids.isEmpty()) {
            Text("No kids yet. Ask your child to register under your email.")
        } else {
            kids.forEach { child ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    onClick = { onChildSelected(child.id) }
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(child.username, fontWeight = FontWeight.Bold)
                        Text("Tap to view progress")
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Code Critters")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "My kid is playing Code Critters to learn programming logic!"
                    )
                }
                ctx.startActivity(Intent.createChooser(intent, "Share via"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Share about Code Critters")
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onNavigate(Screen.RoleSelect) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Logout")
        }
    }
}

// report

@Composable
fun ParentChildReportScreen(
    context: Context,
    childId: String,
    onBack: () -> Unit
) {
    val progress = remember { loadProgressForChild(context, childId) }
    val byGame = progress.groupBy { it.gameId }
    val allStagesCleared = AllGames.all { g ->
        progress.any { it.gameId == g.id && it.success }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("Child Progress", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))

        if (allStagesCleared) {
            Text(
                "🎉 This child has cleared every stage in Code Critters!",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
        }
        byGame.forEach { (gameId, entries) ->
            val definition = AllGames.find { it.id == gameId }
            val successes = entries.count { it.success }
            val attempts = entries.size
            val rate = if (attempts > 0) successes * 100 / attempts else 0

            Text("${definition?.name ?: gameId}: $successes/$attempts successes ($rate%)")
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.height(24.dp))
        Text("Success Rate Chart:", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        ProgressBarChart(entries = progress)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

@Composable
fun ProgressBarChart(entries: List<GameProgressEntry>) {
    // Group entries by game
    val grouped = entries.groupBy { it.gameId }
    fun successRate(gameId: String): Float {
        val list = grouped[gameId] ?: return 0f
        if (list.isEmpty()) return 0f
        val attempts = list.size
        val successes = list.count { it.success }
        return successes.toFloat() / attempts.toFloat()
    }
    val orderedIds = listOf("L1G1", "L1G2", "L1G3", "L2G1", "L2G2", "L2G3")
    val maxBarHeight = 120.dp
    val minBarHeight = 20.dp
    val labelAreaHeight = 32.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(maxBarHeight + labelAreaHeight),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        orderedIds.forEach { id ->
            val rate = successRate(id).coerceIn(0f, 1f)   // 0.0 .. 1.0
            val barHeight = minBarHeight + (maxBarHeight - minBarHeight) * rate

            Column(
                modifier = Modifier.height(maxBarHeight + labelAreaHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(barHeight)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = id.replace("G", "-"),   // L1G1 -> L1-1, etc.
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .height(labelAreaHeight - 8.dp)
                        .width(40.dp)
                )
            }
        }
    }
}

// kid room

@Composable
fun KidAuthScreen(
    context: Context,
    onNavigate: (Screen) -> Unit,
    onChildChanged: (String?) -> Unit
) {
    var isLogin by remember { mutableStateOf(true) }
    var parentEmail by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val db = remember { DatabaseProvider.getDatabase(context) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = if (isLogin) "Kid Login" else "Kid Registration",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(16.dp))
        Row {
            TextButton(onClick = { isLogin = true }) { Text("Login") }
            TextButton(onClick = { isLogin = false }) { Text("Register") }
        }
        Spacer(Modifier.height(16.dp))
        if (!isLogin) {
            OutlinedTextField(
                value = parentEmail,
                onValueChange = { parentEmail = it },
                label = { Text("Parent Email") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it },
            label = { Text("PIN (4 digits)") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation =
                if (showPin) VisualTransformation.None else PasswordVisualTransformation()
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = showPin,
                onCheckedChange = { showPin = it }
            )
            Text("Show PIN")
        }
        Spacer(Modifier.height(8.dp))
        error?.let {
            Text(it, color = Color.Red)
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = {
                if (isLogin) {
                    val child = db.childDao()
                        .getChildByUsernameAndPin(username.trim(), pin)
                    if (child != null) {
                        onChildChanged(child.id)
                        onNavigate(Screen.KidHome(child.id))
                    } else {
                        error = "Invalid username or PIN"
                    }
                } else {
                    val parentByEmail = db.parentDao()
                        .getParentByEmail(parentEmail.trim())

                    if (parentByEmail == null) {
                        error = "Parent email not found"
                    } else if (username.isBlank() || pin.length < 4) {
                        error = "Enter username and 4-digit PIN"
                    } else {
                        val newChild = ChildAccount(
                            parentId = parentByEmail.id,
                            username = username.trim(),
                            pin = pin
                        )
                        db.childDao().insertChild(newChild)
                        onChildChanged(newChild.id)
                        onNavigate(Screen.KidHome(newChild.id))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLogin) "Login" else "Register")
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = { onNavigate(Screen.RoleSelect); onChildChanged(null) }) {
            Text("Back")
        }
    }
}

// kid home + level select + game select

@Composable
fun KidHomeScreen(
    childId: String,
    onNavigate: (Screen) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Welcome!", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onNavigate(Screen.LevelSelect(childId)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Game")
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onNavigate(Screen.RoleSelect) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Exit")
        }
    }
}

@Composable
fun LevelSelectScreen(
    childId: String,
    onNavigate: (Screen) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("Choose Level", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { onNavigate(Screen.GameSelect(childId, 1)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Level 1 – Beginner")
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onNavigate(Screen.GameSelect(childId, 2)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Level 2 – Advanced")
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { onNavigate(Screen.KidHome(childId)) }, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

@Composable
fun GameSelectScreen(
    childId: String,
    level: Int,
    onNavigate: (Screen) -> Unit
) {
    val games = remember { gamesForLevel(level) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("Level $level", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        games.forEach { game ->
            Card(
                onClick = { onNavigate(Screen.GamePlay(childId, game.id)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(game.name, fontWeight = FontWeight.Bold)
                    Text("Grid ${game.gridSize}×${game.gridSize}")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onNavigate(Screen.LevelSelect(childId)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back")
        }
    }
}

// game screeen

@Composable
fun GameScreen(
    context: Context,
    childId: String,
    gameId: String,
    onBackToLevel: () -> Unit,
    onGoToGame: (String) -> Unit,
    onCompletedAll: () -> Unit
) {
    val game = AllGames.first { it.id == gameId }
    val gridSize = game.gridSize
    val gamesInLevel = gamesForLevel(game.level)
    val currentIndexInLevel = gamesInLevel.indexOfFirst { it.id == game.id }
    val nextGameIdInLevel = gamesInLevel.getOrNull(currentIndexInLevel + 1)?.id
    val isLastInLevel = nextGameIdInLevel == null
    val isFinalGameOverall = game.level == 2 && isLastInLevel
    val isLastOfLevelOne = game.level == 1 && isLastInLevel
    var commands by remember(gameId) { mutableStateOf<List<CommandType>>(emptyList()) }
    var attempts by remember { mutableStateOf(0) }
    var showResultDialog by remember { mutableStateOf(false) }
    var lastRunSuccess by remember { mutableStateOf(false) }
    var posX by remember(gameId) { mutableStateOf(game.startX) }
    var posY by remember(gameId) { mutableStateOf(game.startY) }
    var isRunning by remember { mutableStateOf(false) }
    var startTime by remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()
    val bgPlayer = remember {
        MediaPlayer.create(context, R.raw.bg_music).apply {
            isLooping = true
        }
    }
    LaunchedEffect(Unit) {
        if (!bgPlayer.isPlaying) bgPlayer.start()
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                bgPlayer.stop()
            } catch (_: Exception) {
            }
            bgPlayer.release()
        }
    }
    fun playSound(resId: Int) {
        val p = MediaPlayer.create(context, resId)
        p.setOnCompletionListener { mp -> mp.release() }
        p.start()
    }
    suspend fun applyCommand(step: CommandType): Boolean {
        val newX = when (step) {
            CommandType.MOVE_LEFT -> posX - 1
            CommandType.MOVE_RIGHT -> posX + 1
            else -> posX
        }
        val newY = when (step) {
            CommandType.MOVE_UP -> posY - 1
            CommandType.MOVE_DOWN -> posY + 1
            else -> posY
        }
        if (newX !in 0 until gridSize || newY !in 0 until gridSize) {
            return false
        }
        if (game.obstacles.contains(newX to newY)) {
            return false
        }
        posX = newX
        posY = newY
        delay(300)
        return true
    }
    suspend fun runProgram() {
        isRunning = true
        attempts++
        startTime = System.currentTimeMillis()
        posX = game.startX
        posY = game.startY
        delay(150)
        var success = true
        var i = 0
        while (i < commands.size) {
            val cmd = commands[i]
            if (cmd == CommandType.LOOP_TWICE) {
                if (i + 1 < commands.size) {
                    val next = commands[i + 1]
                    repeat(2) {
                        if (!applyCommand(next)) {
                            success = false
                            return@repeat
                        }
                    }
                    if (!success) break
                }
                i += 2
            } else {
                if (!applyCommand(cmd)) {
                    success = false
                    break
                }
                i++
            }
        }
        if (posX != game.goalX || posY != game.goalY) {
            success = false
        }
        if (!success) {
            commands = emptyList()
            posX = game.startX
            posY = game.startY
        }
        isRunning = false
        lastRunSuccess = success
        val duration = System.currentTimeMillis() - startTime
        logGameProgress(
            context,
            GameProgressEntry(
                timestamp = System.currentTimeMillis(),
                childId = childId,
                gameId = game.id,
                level = game.level,
                attempts = attempts,
                success = success,
                durationMillis = duration
            )
        )
        playSound(if (success) R.raw.success_sound else R.raw.fail_sound)
        showResultDialog = true
    }
    if (showResultDialog) {
        AlertDialog(
            onDismissRequest = { showResultDialog = false },
            title = {
                Text(
                    if (lastRunSuccess) {
                        if (isFinalGameOverall) "Amazing!" else "Great job!"
                    } else {
                        "Try again!"
                    }
                )
            },
            text = {
                Text(
                    when {
                        lastRunSuccess && isFinalGameOverall ->
                            "You completed every stage in Code Critters!\nYour parent can see this in their report."
                        lastRunSuccess && isLastOfLevelOne ->
                            "You finished all games in Level 1. Want to move on to Level 2?"
                        lastRunSuccess ->
                            "You helped the critter reach the goal! Ready for the next stage?"
                        else ->
                            "The critter didn't reach the goal. Adjust your commands and try again."
                    }
                )
            },
            confirmButton = {
                if (lastRunSuccess) {
                    when {
                        isFinalGameOverall -> {
                            TextButton(
                                onClick = {
                                    showResultDialog = false
                                    onCompletedAll()
                                }
                            ) {
                                Text("Finish")
                            }
                        }

                        isLastOfLevelOne -> {
                            TextButton(
                                onClick = {
                                    showResultDialog = false
                                    val firstLevel2 = AllGames.firstOrNull { it.level == 2 }
                                    if (firstLevel2 != null) {
                                        onGoToGame(firstLevel2.id)
                                    } else {
                                        onBackToLevel()
                                    }
                                }
                            ) {
                                Text("Go to Level 2")
                            }
                        }

                        nextGameIdInLevel != null -> {
                            TextButton(
                                onClick = {
                                    showResultDialog = false
                                    onGoToGame(nextGameIdInLevel)
                                }
                            ) {
                                Text("Next Stage")
                            }
                        }
                    }
                } else {
                    Button(onClick = { showResultDialog = false }) {
                        Text("Try again!")
                    }
                }
            },
            dismissButton = {
                if (lastRunSuccess) {
                    TextButton(
                        onClick = {
                            showResultDialog = false
                            onBackToLevel()
                        }
                    ) {
                        Text("Back to Level")
                    }
                } else {
                }
            }
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Text(game.name, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Level ${game.level}", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(gridSize) { y ->
                        Row(modifier = Modifier.weight(1f)) {
                            repeat(gridSize) { x ->
                                val isGoal = (x == game.goalX && y == game.goalY)
                                val isObstacle = game.obstacles.contains(x to y)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(1.dp, Color.Black)
                                        .background(
                                            when {
                                                isGoal -> Color(0xFFFFF59D)
                                                isObstacle -> Color(0xFFB0BEC5)
                                                else -> Color(0xFFE3F2FD)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isGoal) {
                                        Image(
                                            painter = painterResource(id = R.drawable.goal_star),
                                            contentDescription = "Goal",
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    if (isObstacle) {
                                        Image(
                                            painter = painterResource(id = R.drawable.obstacle_rock),
                                            contentDescription = "Obstacle",
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    if (x == posX && y == posY) {
                                        Image(
                                            painter = painterResource(id = R.drawable.critter),
                                            contentDescription = "Critter",
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Program:", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFE1F5FE))
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (commands.isEmpty()) {
                Text(
                    "Tap or drag commands from below to add them here.",
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                commands.forEachIndexed { index, cmd ->
                    CommandChip(
                        command = cmd,
                        draggable = false,
                        onClick = {
                            commands = commands.toMutableList().also { it.removeAt(index) }
                        }
                    )
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Commands:", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            game.allowedCommands.forEach { cmd ->
                var dragOffset by remember { mutableStateOf(0f) }
                val draggableState = rememberDraggableState { delta ->
                    dragOffset += delta
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .draggable(
                            state = draggableState,
                            orientation = Orientation.Vertical,
                            onDragStopped = {
                                commands = commands + cmd
                                dragOffset = 0f
                            }
                        )
                ) {
                    CommandChip(
                        command = cmd,
                        draggable = true,
                        onClick = {
                            commands = commands + cmd
                        },
                        extraAlpha = 1f - (kotlin.math.abs(dragOffset) / 300f).coerceIn(0f, 0.5f)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = {
                    if (!isRunning && commands.isNotEmpty()) {
                        playSound(R.raw.click_sound)
                        scope.launch { runProgram() }
                    }
                },
                enabled = !isRunning && commands.isNotEmpty()
            ) {
                Text("Run")
            }
            Button(
                onClick = { commands = emptyList() },
                enabled = !isRunning
            ) {
                Text("Clear")
            }
            Button(
                onClick = { onBackToLevel() },
                enabled = !isRunning
            ) {
                Text("Back")
            }
        }
    }
}

@Composable
fun CommandChip(
    command: CommandType,
    draggable: Boolean,
    onClick: () -> Unit,
    extraAlpha: Float = 1f
) {
    val label = when (command) {
        CommandType.MOVE_UP -> "↑"
        CommandType.MOVE_DOWN -> "↓"
        CommandType.MOVE_LEFT -> "←"
        CommandType.MOVE_RIGHT -> "→"
        CommandType.LOOP_TWICE -> "Loop×2"
    }
    Button(
        onClick = onClick,
        modifier = Modifier.alpha(extraAlpha)
    ) {
        Text(
            label,
            fontWeight = FontWeight.Bold
        )
    }
}
