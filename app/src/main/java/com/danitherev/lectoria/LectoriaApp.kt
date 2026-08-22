package com.danitherev.lectoria

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point for Hilt.
 *
 * Bootstraps the singleton dependency graph. Every dependency in the app is
 * created by Hilt; nothing is manually instantiated.
 */
@HiltAndroidApp
class LectoriaApp : Application()
