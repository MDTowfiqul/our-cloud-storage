package com.drdisagree.teledrive.core.migrate

import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val migrateModule = module {
    single<TakeoutSourceAccess> { AndroidTakeoutSourceAccess(androidContext()) }
    singleOf(::WorkMigrationScheduler) bind MigrationScheduler::class
    workerOf(::MigrationWorker)
}
