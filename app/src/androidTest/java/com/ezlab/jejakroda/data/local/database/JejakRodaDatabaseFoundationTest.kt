package com.ezlab.jejakroda.data.local.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ezlab.jejakroda.data.local.entity.ExpenseCategoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JejakRodaDatabaseFoundationTest {

    private lateinit var database: JejakRodaDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, JejakRodaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun expenseCategoryDaoInsertsAndObservesCategories() = runTest {
        val dao = database.expenseCategoryDao()
        dao.insert(
            ExpenseCategoryEntity(
                id = "cat-custom-1",
                code = null,
                name = "Cuci Kendaraan",
                iconName = "local_car_wash",
                colorHex = "#0EA5E9",
                isSystemDefault = false,
                isArchived = false,
                sortOrder = 9
            )
        )

        val active = dao.observeActiveCategories().first()
        assertEquals(1, active.size)
        assertEquals("Cuci Kendaraan", active.first().name)
        assertNotNull(database.openHelper.writableDatabase)
    }
}
