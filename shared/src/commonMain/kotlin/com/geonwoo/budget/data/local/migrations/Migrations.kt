package com.geonwoo.budget.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `accounts` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `initialBalance` INTEGER NOT NULL,
                `colorArgb` INTEGER NOT NULL,
                `iconKey` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `isArchived` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_sortOrder` ON `accounts` (`sortOrder`)")
        connection.execSQL(
            """
            INSERT INTO accounts (id, name, type, initialBalance, colorArgb, iconKey, sortOrder, isArchived)
            VALUES (1, '현금', 'CASH', 0, -9715830, 'wallet', 0, 0)
            """.trimIndent()
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `transactions_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `type` TEXT NOT NULL,
                `amount` INTEGER NOT NULL,
                `categoryId` INTEGER,
                `accountId` INTEGER,
                `toAccountId` INTEGER,
                `transferGroupId` TEXT,
                `date` INTEGER NOT NULL,
                `time` INTEGER,
                `memo` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(`toAccountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO transactions_new (id, type, amount, categoryId, accountId, toAccountId, transferGroupId, date, time, memo, createdAt, updatedAt)
            SELECT id, type, amount, categoryId, 1, NULL, NULL, date, time, memo, createdAt, updatedAt FROM transactions
            """.trimIndent()
        )
        connection.execSQL("DROP TABLE transactions")
        connection.execSQL("ALTER TABLE transactions_new RENAME TO transactions")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `budgets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `categoryId` INTEGER,
                `yearMonth` TEXT NOT NULL,
                `amount` INTEGER NOT NULL,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_categoryId` ON `budgets` (`categoryId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_yearMonth` ON `budgets` (`yearMonth`)")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `recurring_rules` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `type` TEXT NOT NULL,
                `amount` INTEGER NOT NULL,
                `categoryId` INTEGER,
                `accountId` INTEGER,
                `toAccountId` INTEGER,
                `memo` TEXT NOT NULL,
                `frequency` TEXT NOT NULL,
                `intervalCount` INTEGER NOT NULL,
                `dayOfMonthOrWeek` INTEGER,
                `startDate` INTEGER NOT NULL,
                `endDate` INTEGER,
                `nextDueDate` INTEGER NOT NULL,
                `isActive` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_nextDueDate` ON `recurring_rules` (`nextDueDate`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_isActive` ON `recurring_rules` (`isActive`)")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `accounts` ADD COLUMN `ledgerScope` TEXT NOT NULL DEFAULT 'ALLOWANCE'")
        connection.execSQL("ALTER TABLE `accounts` ADD COLUMN `billingDay` INTEGER")
        connection.execSQL("ALTER TABLE `accounts` ADD COLUMN `monthlyTarget` INTEGER")
        connection.execSQL("ALTER TABLE `accounts` ADD COLUMN `linkedAccountId` INTEGER")
        connection.execSQL("ALTER TABLE `budgets` ADD COLUMN `ledgerScope` TEXT NOT NULL DEFAULT 'ALLOWANCE'")
    }
}
