package com.ontariofishingmap.app

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.ontariofishingmap.app.data.FishingDatabase
import com.ontariofishingmap.app.data.FishingRepository

class OntarioFishingApp : Application() {

    val database: FishingDatabase by lazy { FishingDatabase.getInstance(this) }
    val repository: FishingRepository by lazy { FishingRepository(database.fishingSpotDao()) }

    override fun onCreate() {
        super.onCreate()
        MobileAds.initialize(this) {}
    }
}
