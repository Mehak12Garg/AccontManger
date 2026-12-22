package com.mykhata.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mykhata.app.data.AppDatabase
import com.mykhata.app.data.Kind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Builds a database exactly like the OLD app (version 1), then opens it with the NEW app code. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @Test fun existingVersion1DataSurvivesAndIsMarkedForSync() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration_test.db"
        ctx.deleteDatabase(name)

        val raw = SQLiteDatabase.openOrCreateDatabase(ctx.getDatabasePath(name), null)
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `customers` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `mobile` TEXT NOT NULL, " +
                "`address` TEXT NOT NULL, `notes` TEXT NOT NULL, `openingBalance` INTEGER NOT NULL, `dueDate` INTEGER, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_mobile` ON `customers` (`mobile`)")
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `transactions` (`id` TEXT NOT NULL, `customerId` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                "`amount` INTEGER NOT NULL, `description` TEXT NOT NULL, `date` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), FOREIGN KEY(`customerId`) REFERENCES `customers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_customerId` ON `transactions` (`customerId`)")
        raw.execSQL("INSERT INTO customers VALUES ('c1','Old Customer','9000000009','','',0,NULL,1000)")
        raw.execSQL("INSERT INTO transactions VALUES ('t1','c1','GIVEN',200000,'old',2000,2000)")
        raw.execSQL("INSERT INTO transactions VALUES ('t2','c1','RECEIVED',50000,'old',3000,3000)")
        raw.version = 1
        raw.close()

        val db = AppDatabase.build(ctx, name) // runs MIGRATION_1_2 and Room's schema validation
        val list = db.dao().observeSummaries(Kind.CUSTOMER).first()
        assertEquals(1, list.size)
        assertEquals(150000L, list[0].balance)       // balance unchanged
        assertEquals(Kind.CUSTOMER, list[0].customer.kind)
        assertEquals(false, list[0].customer.synced)  // will upload on first login
        assertEquals(2, db.dao().getDirtyTransactions().size)
        db.close()
        ctx.deleteDatabase(name)
    }
}
