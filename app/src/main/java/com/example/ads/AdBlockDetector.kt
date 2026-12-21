package com.example.ads

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress

data class AdBlockCheckResult(
    val isBlocked: Boolean,
    val reasonAr: String = "",
    val reasonEn: String = "",
    val hasPrivateDnsBlocker: Boolean = false,
    val hasSinkholeDns: Boolean = false,
    val hasVpnActive: Boolean = false
) {
    companion object {
        val CLEAR = AdBlockCheckResult(isBlocked = false)
    }
}

/**
 * Lightweight, privacy-friendly ad-blocker detector (no extra permissions required).
 * Detects:
 *  1. Android Private DNS configured with known ad-blocking providers (AdGuard, NextDNS, etc.).
 *  2. Hosts-file / DNS sinkhole redirecting major ad SDK endpoints to loopback/unspecified IPs.
 *  3. Local filtering VPNs that cause ad SDK DNS resolution failures while internet is active.
 */
object AdBlockDetector {
    private val KNOWN_ADBLOCK_DNS_KEYWORDS = listOf(
        "adguard",
        "nextdns",
        "controld",
        "rethinkdns",
        "mullvad",
        "cleanbrowsing",
        "pihole",
        "dnsforge",
        "adblock",
        "blokada",
        "ahadns",
        "libredns",
        "quad9"
    )

    private val AD_PROBE_HOSTS = listOf(
        "googleads.g.doubleclick.net",
        "pagead2.googlesyndication.com",
        "info.startappservice.com",
        "ms.applovin.com"
    )

    suspend fun check(context: Context): AdBlockCheckResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext

        val privateDnsMode = runCatching {
            Settings.Global.getString(appContext.contentResolver, "private_dns_mode").orEmpty()
        }.getOrDefault("")
        val privateDnsHost = runCatching {
            Settings.Global.getString(appContext.contentResolver, "private_dns_specifier").orEmpty()
        }.getOrDefault("").lowercase()

        val hasPrivateDnsBlocker = privateDnsMode.equals("hostname", ignoreCase = true) &&
            KNOWN_ADBLOCK_DNS_KEYWORDS.any { privateDnsHost.contains(it) }

        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val capabilities = cm?.getNetworkCapabilities(activeNetwork)
        val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val hasVpnActive = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true

        var sinkholeHits = 0
        var failedLookups = 0

        if (hasInternet) {
            for (host in AD_PROBE_HOSTS) {
                try {
                    val addresses = InetAddress.getAllByName(host)
                    val isSinkholed = addresses.isEmpty() || addresses.any { addr ->
                        addr.isLoopbackAddress || addr.isAnyLocalAddress
                    }
                    if (isSinkholed) {
                        sinkholeHits++
                    }
                } catch (_: Exception) {
                    failedLookups++
                }
            }
        }

        val hasSinkholeDns = sinkholeHits > 0
        val vpnBlockingAds = hasVpnActive && hasInternet && (failedLookups >= 2)

        when {
            hasPrivateDnsBlocker -> AdBlockCheckResult(
                isBlocked = true,
                reasonAr = "تم رصد حاجب إعلانات عبر DNS الخاص ($privateDnsHost). أوقفه مؤقتاً لإظهار الإعلان وفتح الصندوق.",
                reasonEn = "Ad-blocking Private DNS detected ($privateDnsHost). Disable it temporarily to load rewarded ads.",
                hasPrivateDnsBlocker = true,
                hasSinkholeDns = hasSinkholeDns,
                hasVpnActive = hasVpnActive
            )

            hasSinkholeDns -> AdBlockCheckResult(
                isBlocked = true,
                reasonAr = "تم رصد حظر لنطاقات الإعلانات (ملف Hosts أو تطبيق حجب إعلانات). عطّله مؤقتاً للمتابعة.",
                reasonEn = "Ad domains are blocked locally (Hosts / Ad-Blocker). Disable it temporarily to continue.",
                hasPrivateDnsBlocker = false,
                hasSinkholeDns = true,
                hasVpnActive = hasVpnActive
            )

            vpnBlockingAds -> AdBlockCheckResult(
                isBlocked = true,
                reasonAr = "يبدو أن تطبيق VPN أو جدار حماية يحجب الإعلانات حالياً. أوقفه مؤقتاً ثم أعد الفحص.",
                reasonEn = "Your active VPN or firewall appears to be blocking ads. Pause it temporarily and recheck.",
                hasPrivateDnsBlocker = false,
                hasSinkholeDns = false,
                hasVpnActive = true
            )

            else -> AdBlockCheckResult(
                isBlocked = false,
                hasPrivateDnsBlocker = false,
                hasSinkholeDns = false,
                hasVpnActive = hasVpnActive
            )
        }
    }
}
