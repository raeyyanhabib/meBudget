package com.mebudget.app

import android.app.Application

class MeBudgetApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
