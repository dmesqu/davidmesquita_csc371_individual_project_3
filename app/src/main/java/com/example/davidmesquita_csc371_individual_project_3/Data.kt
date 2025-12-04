package com.example.davidmesquita_csc371_individual_project_3

import android.content.Context
import java.io.File

enum class CommandType {
    MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT, LOOP_TWICE
}

data class GameDefinition(
    val id: String,
    val level: Int,
    val name: String,
    val gridSize: Int = 5,
    val startX: Int,
    val startY: Int,
    val goalX: Int,
    val goalY: Int,
    val obstacles: Set<Pair<Int, Int>>,
    val allowedCommands: List<CommandType>
)

data class GameProgressEntry(
    val timestamp: Long,
    val childId: String,
    val gameId: String,
    val level: Int,
    val attempts: Int,
    val success: Boolean,
    val durationMillis: Long
)

private const val PROGRESS_FILE = "progress_log.csv"

fun logGameProgress(context: Context, entry: GameProgressEntry) {
    val file = File(context.filesDir, PROGRESS_FILE)
    if (!file.exists()) {
        file.writeText("timestamp,childId,gameId,level,attempts,success,duration\n")
    }
    val line = "${entry.timestamp},${entry.childId},${entry.gameId},${entry.level}," +
            "${entry.attempts},${entry.success},${entry.durationMillis}\n"
    file.appendText(line)
}

fun loadProgressForChild(context: Context, childId: String): List<GameProgressEntry> {
    val file = File(context.filesDir, PROGRESS_FILE)
    if (!file.exists()) return emptyList()
    return file.readLines()
        .drop(1) // skip header
        .mapNotNull { line ->
            val parts = line.split(",")
            if (parts.size == 7 && parts[1] == childId) {
                GameProgressEntry(
                    timestamp = parts[0].toLongOrNull() ?: 0L,
                    childId = parts[1],
                    gameId = parts[2],
                    level = parts[3].toIntOrNull() ?: 1,
                    attempts = parts[4].toIntOrNull() ?: 1,
                    success = parts[5].toBooleanStrictOrNull() ?: false,
                    durationMillis = parts[6].toLongOrNull() ?: 0L
                )
            } else null
        }
}

// Game list

val AllGames: List<GameDefinition> = listOf(
    // Level 1
    GameDefinition(
        id = "L1G1",
        level = 1,
        name = "Straight Line",
        gridSize = 5,
        startX = 0,
        startY = 2,
        goalX = 4,
        goalY = 2,
        obstacles = emptySet(),
        allowedCommands = listOf(
            CommandType.MOVE_RIGHT, CommandType.MOVE_UP, CommandType.MOVE_DOWN
        )
    ),
    GameDefinition(
        id = "L1G2",
        level = 1,
        name = "Simple Maze",
        gridSize = 5,
        startX = 0,
        startY = 4,
        goalX = 4,
        goalY = 0,
        obstacles = setOf(
            1 to 4, 1 to 3, 2 to 3, 3 to 3
        ),
        allowedCommands = listOf(
            CommandType.MOVE_RIGHT, CommandType.MOVE_UP, CommandType.MOVE_DOWN
        )
    ),
    GameDefinition(
        id = "L1G3",
        level = 1,
        name = "Collect the Star",
        gridSize = 5,
        startX = 2,
        startY = 4,
        goalX = 2,
        goalY = 0,
        obstacles = setOf(
            2 to 2
        ),
        allowedCommands = listOf(
            CommandType.MOVE_UP, CommandType.MOVE_LEFT, CommandType.MOVE_RIGHT
        )
    ),

    // Level 2
    GameDefinition(
        id = "L2G1",
        level = 2,
        name = "Avoid the Rocks",
        gridSize = 5,
        startX = 0,
        startY = 4,
        goalX = 4,
        goalY = 4,
        obstacles = setOf(
            1 to 4, 2 to 4, 3 to 4
        ),
        allowedCommands = listOf(
            CommandType.MOVE_UP, CommandType.MOVE_RIGHT, CommandType.MOVE_DOWN
        )
    ),
    GameDefinition(
        id = "L2G2",
        level = 2,
        name = "Limited Path",
        gridSize = 5,
        startX = 0,
        startY = 0,
        goalX = 4,
        goalY = 4,
        obstacles = setOf(
            2 to 2
        ),
        allowedCommands = listOf(
            CommandType.MOVE_RIGHT, CommandType.MOVE_DOWN, CommandType.MOVE_LEFT
        )
    ),
    GameDefinition(
        id = "L2G3",
        level = 2,
        name = "Loops Challenge",
        gridSize = 5,
        startX = 0,
        startY = 2,
        goalX = 4,
        goalY = 2,
        obstacles = setOf(
            2 to 2
        ),
        allowedCommands = listOf(
            CommandType.MOVE_RIGHT, CommandType.MOVE_UP, CommandType.MOVE_DOWN, CommandType.LOOP_TWICE
        )
    )
)

fun gamesForLevel(level: Int): List<GameDefinition> =
    AllGames.filter { it.level == level }
