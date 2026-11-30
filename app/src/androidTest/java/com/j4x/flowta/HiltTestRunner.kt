package com.j4x.flowta

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication
import java.io.File
import java.util.UUID

/**
 * Runs instrumented tests inside [HiltTestApplication] with an isolated `filesDir`, so DataStore
 * (settings) never reads or writes the real app's files. The database is isolated separately by
 * [com.j4x.flowta.di.TestDatabaseModule] (in-memory). Settings between tests are reset with
 * [com.j4x.flowta.util.resetSettings].
 */
class HiltTestRunner : AndroidJUnitRunner() {

    private var isolatedFilesDir: File? = null

    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application {
        val base = context!!
        val dir = File(base.cacheDir, "androidtest-${UUID.randomUUID()}").also { it.mkdirs() }
        isolatedFilesDir = dir
        val isolated = object : ContextWrapper(base) {
            override fun getFilesDir(): File = dir
        }
        return super.newApplication(cl, HiltTestApplication::class.java.name, isolated)
    }

    override fun onDestroy() {
        isolatedFilesDir?.deleteRecursively()
        super.onDestroy()
    }
}
