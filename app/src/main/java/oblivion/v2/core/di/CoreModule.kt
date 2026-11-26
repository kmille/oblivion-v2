package oblivion.v2.core.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import oblivion.v2.core.deadman.DeadmanConfigStore
import oblivion.v2.core.guard.GuardConfigStore
import oblivion.v2.core.prefs.SecurePrefs
import oblivion.v2.core.scheduled.ScheduledWipeStore
import oblivion.v2.core.wipe.WipeGateway
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoreModule {
    /** Device-protected store: readable before the first unlock (see [SecurePrefs]). */
    @Provides
    @Singleton
    fun provideSecurePrefs(@ApplicationContext context: Context): SecurePrefs =
        SecurePrefs.create(context)

    @Provides
    @Singleton
    fun provideGuardConfigStore(securePrefs: SecurePrefs): GuardConfigStore =
        GuardConfigStore(securePrefs)

    @Provides
    @Singleton
    fun provideWipeGateway(@ApplicationContext context: Context): WipeGateway =
        WipeGateway(context)

    @Provides
    @Singleton
    fun provideDeadmanConfigStore(securePrefs: SecurePrefs): DeadmanConfigStore =
        DeadmanConfigStore(securePrefs)

    @Provides
    @Singleton
    fun provideScheduledWipeStore(securePrefs: SecurePrefs): ScheduledWipeStore =
        ScheduledWipeStore(securePrefs)
}
