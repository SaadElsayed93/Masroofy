package com.saad.masroofy.app

import android.app.Application
import com.saad.masroofy.data.local.MasroofyDatabase
import com.saad.masroofy.data.repository.MasroofyRepository

class MasroofyApp : Application() {
    val database: MasroofyDatabase by lazy { MasroofyDatabase.getInstance(this) }
    val repository: MasroofyRepository by lazy { MasroofyRepository(database) }
}
