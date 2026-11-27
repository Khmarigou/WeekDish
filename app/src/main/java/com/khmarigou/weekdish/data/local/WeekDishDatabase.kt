package com.khmarigou.weekdish.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.khmarigou.weekdish.data.local.dao.AppMetaDao
import com.khmarigou.weekdish.data.local.dao.RecipeDao
import com.khmarigou.weekdish.data.local.entity.AppMetaEntity
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeEntity
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity

@Database(
    entities = [
        AppMetaEntity::class,
        IngredientEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        RecipeStepEntity::class,
        RecipeTagEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(RoomTypeConverters::class)
abstract class WeekDishDatabase : RoomDatabase() {
    abstract fun appMetaDao(): AppMetaDao
    abstract fun recipeDao(): RecipeDao

    companion object {
        const val DATABASE_NAME = "weekdish.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ingredients` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `normalizedName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `defaultUnit` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ingredients_normalizedName` ON `ingredients` (`normalizedName`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `baseServings` INTEGER NOT NULL,
                        `prepTimeMinutes` INTEGER NOT NULL,
                        `cookTimeMinutes` INTEGER NOT NULL,
                        `imageUri` TEXT,
                        `sourceUrl` TEXT
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_ingredients` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` INTEGER NOT NULL,
                        `ingredientId` INTEGER NOT NULL,
                        `quantity` REAL,
                        `unit` TEXT NOT NULL,
                        `note` TEXT,
                        `position` INTEGER NOT NULL,
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE ,
                        FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_recipeId` ON `recipe_ingredients` (`recipeId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_ingredientId` ON `recipe_ingredients` (`ingredientId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_steps` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        `instruction` TEXT NOT NULL,
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_steps_recipeId` ON `recipe_steps` (`recipeId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_tags` (
                        `recipeId` INTEGER NOT NULL,
                        `tag` TEXT NOT NULL,
                        PRIMARY KEY(`recipeId`, `tag`),
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_tags_recipeId` ON `recipe_tags` (`recipeId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_tags_tag` ON `recipe_tags` (`tag`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ingredients_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `normalizedName` TEXT NOT NULL,
                        `defaultUnit` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `ingredients_new` (`id`, `name`, `normalizedName`, `defaultUnit`)
                    SELECT `id`, `name`, `normalizedName`, `defaultUnit` FROM `ingredients`
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TEMP TABLE `recipe_ingredients_backup` AS
                    SELECT `id`, `recipeId`, `ingredientId`, `quantity`, `unit`, `note`, `position`
                    FROM `recipe_ingredients`
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE `recipe_ingredients`")
                db.execSQL("DROP TABLE `ingredients`")
                db.execSQL("ALTER TABLE `ingredients_new` RENAME TO `ingredients`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_ingredients` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` INTEGER NOT NULL,
                        `ingredientId` INTEGER NOT NULL,
                        `quantity` REAL,
                        `unit` TEXT NOT NULL,
                        `note` TEXT,
                        `position` INTEGER NOT NULL,
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE ,
                        FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `recipe_ingredients` (`id`, `recipeId`, `ingredientId`, `quantity`, `unit`, `note`, `position`)
                    SELECT `id`, `recipeId`, `ingredientId`, `quantity`, `unit`, `note`, `position`
                    FROM `recipe_ingredients_backup`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `recipe_ingredients_backup`")

                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ingredients_normalizedName` ON `ingredients` (`normalizedName`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_recipeId` ON `recipe_ingredients` (`recipeId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_ingredientId` ON `recipe_ingredients` (`ingredientId`)"
                )
            }
        }
    }
}
