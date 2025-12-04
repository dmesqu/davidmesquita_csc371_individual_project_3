package com.example.davidmesquita_csc371_individual_project_3

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import java.util.UUID


@Entity(tableName = "parents")
data class ParentAccount(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val email: String,
    val password: String
)

@Entity(tableName = "children")
data class ChildAccount(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val parentId: String,
    val username: String,
    val pin: String
)

@Dao
interface ParentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertParent(parent: ParentAccount)

    @Query("SELECT * FROM parents WHERE email = :email AND password = :password LIMIT 1")
    fun getParentByEmailAndPassword(email: String, password: String): ParentAccount?

    @Query("SELECT * FROM parents WHERE email = :email LIMIT 1")
    fun getParentByEmail(email: String): ParentAccount?

    @Query("SELECT * FROM parents")
    fun getAllParents(): List<ParentAccount>

    @Query("SELECT * FROM parents WHERE id = :id LIMIT 1")
    fun getParentById(id: String): ParentAccount?
}

@Dao
interface ChildDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertChild(child: ChildAccount)

    @Query("SELECT * FROM children WHERE username = :username AND pin = :pin LIMIT 1")
    fun getChildByUsernameAndPin(username: String, pin: String): ChildAccount?

    @Query("SELECT * FROM children WHERE parentId = :parentId")
    fun getChildrenForParent(parentId: String): List<ChildAccount>

    @Query("SELECT * FROM children WHERE id = :id LIMIT 1")
    fun getChildById(id: String): ChildAccount?
}

@Database(
    entities = [ParentAccount::class, ChildAccount::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun parentDao(): ParentDao
    abstract fun childDao(): ChildDao
}

// Singleton provider
object DatabaseProvider {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "code_critters_db"
            )
                .allowMainThreadQueries()
                .build()
            INSTANCE = instance
            instance
        }
    }
}
