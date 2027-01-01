package com.ontariofishingmap.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.ontariofishingmap.app.R

@Composable
fun AdMobBanner(modifier: Modifier = Modifier) {
    val adWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(320)

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp)
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            factory = { context ->
                val adaptiveSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                    context,
                    adWidthDp
                )
                AdView(context).apply {
                    setAdSize(adaptiveSize)
                    adUnitId = context.getString(R.string.banner_ad_unit_id)
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}
