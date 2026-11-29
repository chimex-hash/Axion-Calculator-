package com.axion.precisioncalc.ui.components

import android.view.View
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener

@Composable
fun StartIoBanner(
    modifier: Modifier = Modifier
) {
    var isAdLoaded by remember { mutableStateOf(false) }

    val bannerHeight by animateDpAsState(
        targetValue = if (isAdLoaded) 50.dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "startIoBannerHeight"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .requiredHeight(50.dp),
            factory = { context ->
                Banner(context).apply {
                    setBannerListener(object : BannerListener {
                        override fun onReceiveAd(banner: View?) {
                            isAdLoaded = true
                        }

                        override fun onFailedToReceiveAd(banner: View?) {
                            isAdLoaded = false
                        }

                        override fun onClick(banner: View?) {}

                        override fun onImpression(banner: View?) {}
                    })
                    loadAd()
                }
            }
        )
    }
}
