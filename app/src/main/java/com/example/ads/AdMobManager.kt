package com.example.ads

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Google AdMob integration using official Google sample Ad Unit IDs.
 * Enforces strict policy: NEVER renders or shows any ad when Premium is active
 * or while the user is reading or recording a script.
 */
object AdMobConfig {
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    private fun isEmulatorEnvironment(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val product = Build.PRODUCT.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        return fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator") ||
            fingerprint.contains("test-keys") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            model.contains("cuttlefish") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            hardware.contains("cutf") ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            product.contains("aosp_cf") ||
            manufacturer.contains("genymotion")
    }

    private fun hasActiveNetwork(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    /**
     * Avoids initializing Chromium WebView-backed AdMob components on offline devices or
     * AOSP/Cuttlefish emulators where unsigned WebView seeds log Chromium fatal/error entries.
     */
    fun shouldLoadWebViewAds(context: Context): Boolean {
        return !isEmulatorEnvironment() && hasActiveNetwork(context)
    }

    fun initializeIfSupported(context: Context) {
        if (!shouldLoadWebViewAds(context)) return
        runCatching { MobileAds.initialize(context) }
    }
}

class InterstitialAdController(private val appContext: Context) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var navigationCounter = 0

    fun preloadIfEligible(isPremium: Boolean) {
        if (isPremium || isLoading || interstitialAd != null) return
        if (!AdMobConfig.shouldLoadWebViewAds(appContext)) return
        isLoading = true
        runCatching {
            InterstitialAd.load(
                appContext,
                AdMobConfig.INTERSTITIAL_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoading = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoading = false
                    }
                }
            )
        }.onFailure {
            isLoading = false
        }
    }

    /**
     * Shows an interstitial only at safe non-reading navigation transitions (every 3rd event),
     * and NEVER when Premium is unlocked or while reading a script.
     */
    fun maybeShowAtNavigationPoint(
        activity: Activity?,
        isPremium: Boolean,
        isReadingScript: Boolean
    ) {
        if (isPremium || isReadingScript || activity == null) return
        navigationCounter++
        if (navigationCounter % 3 != 0) {
            preloadIfEligible(isPremium)
            return
        }
        val ad = interstitialAd
        if (ad != null) {
            interstitialAd = null
            runCatching { ad.show(activity) }
            preloadIfEligible(isPremium)
        } else {
            preloadIfEligible(isPremium)
        }
    }
}

@Composable
fun TelePromptBannerAd(
    isPremium: Boolean,
    isReadingScript: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPremium || isReadingScript) return

    val context = LocalContext.current
    val loadLiveSdk = remember(context) { AdMobConfig.shouldLoadWebViewAds(context) }
    var adLoaded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_banner_ad"),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (loadLiveSdk) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        AdView(ctx).apply {
                            setAdSize(AdSize.BANNER)
                            adUnitId = AdMobConfig.BANNER_AD_UNIT_ID
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    adLoaded = true
                                }
                            }
                            runCatching { loadAd(AdRequest.Builder().build()) }
                        }
                    }
                )
            }
            if (!adLoaded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "AD",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Sponsored banner • Upgrade to Premium for ad-free reading",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun TelePromptNativeAdCard(
    isPremium: Boolean,
    isReadingScript: Boolean,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isPremium || isReadingScript) return

    val context = LocalContext.current
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }

    LaunchedEffect(Unit) {
        if (!AdMobConfig.shouldLoadWebViewAds(context)) return@LaunchedEffect
        runCatching {
            val loader = AdLoader.Builder(context, AdMobConfig.NATIVE_AD_UNIT_ID)
                .forNativeAd { ad ->
                    nativeAd?.destroy()
                    nativeAd = ad
                }
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            nativeAd?.destroy()
        }
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val bodyColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary.toArgb()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_native_ad_card"),
        shape = MaterialTheme.shapes.medium,
        color = surfaceColor,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        val loadedAd = nativeAd
        if (loadedAd != null) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                factory = { ctx ->
                    NativeAdView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }
                },
                update = { adView ->
                    adView.removeAllViews()
                    val container = LinearLayout(adView.context).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }

                    val badge = TextView(adView.context).apply {
                        text = "SPONSORED"
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(primaryColor)
                    }
                    container.addView(badge)

                    val headlineView = TextView(adView.context).apply {
                        text = loadedAd.headline.orEmpty()
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(titleColor)
                        setPadding(0, 6, 0, 4)
                    }
                    container.addView(headlineView)
                    adView.headlineView = headlineView

                    if (!loadedAd.body.isNullOrBlank()) {
                        val bodyView = TextView(adView.context).apply {
                            text = loadedAd.body
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                            setTextColor(bodyColor)
                            setPadding(0, 0, 0, 10)
                        }
                        container.addView(bodyView)
                        adView.bodyView = bodyView
                    }

                    if (!loadedAd.callToAction.isNullOrBlank()) {
                        val ctaButton = Button(adView.context).apply {
                            text = loadedAd.callToAction
                            setBackgroundColor(primaryColor)
                            setTextColor(onPrimaryColor)
                            gravity = Gravity.CENTER
                        }
                        container.addView(ctaButton)
                        adView.callToActionView = ctaButton
                    }

                    adView.addView(container)
                    adView.setNativeAd(loadedAd)
                }
            )
        } else {
            // Graceful offline/loading native sponsor slot with direct upgrade CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "SPONSORED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "TelePrompt Pro Studio",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Remove all banner, native & interstitial ads and unlock studio serif/mono fonts & unlimited reading presets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.TextButton(
                    onClick = onUpgradeClick,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Explore Premium")
                }
            }
        }
    }
}
