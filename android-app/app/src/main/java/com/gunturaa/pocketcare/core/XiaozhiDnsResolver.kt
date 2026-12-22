package com.gunturaa.pocketcare.core

import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * VPN & Tailscale-friendly DNS resolver for Pita / Xiaozhi connections.
 * 1) Tries Android system DNS first and prioritizes IPv4 to avoid broken VPN IPv6 routes.
 * 2) If VPN/Tailscale MagicDNS fails to resolve public hostnames, falls back to direct-IP
 *    DNS-over-HTTPS (Cloudflare 1.1.1.1 -> Google 8.8.8.8) with zero DNS recursion.
 */
object XiaozhiDnsResolver : Dns {

    private val dohHttp = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    override fun lookup(hostname: String): List<InetAddress> {
        val sysResult = try {
            Dns.SYSTEM.lookup(hostname)
        } catch (_: Exception) {
            emptyList()
        }
        if (sysResult.isNotEmpty()) {
            return sysResult.sortedBy { if (it is Inet4Address) 0 else 1 }
        }

        val dohAddresses = lookupViaDoh("https://1.1.1.1/dns-query?name=$hostname&type=A")
            .ifEmpty { lookupViaDoh("https://8.8.8.8/resolve?name=$hostname&type=A") }
        if (dohAddresses.isNotEmpty()) {
            return dohAddresses
        }
        throw UnknownHostException("Unable to resolve host $hostname via System DNS or DoH")
    }

    private fun lookupViaDoh(url: String): List<InetAddress> {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .build()
            dohHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val json = JSONObject(resp.body?.string().orEmpty())
                val answers = json.optJSONArray("Answer") ?: return emptyList()
                val out = mutableListOf<InetAddress>()
                for (i in 0 until answers.length()) {
                    val item = answers.optJSONObject(i) ?: continue
                    if (item.optInt("type", -1) == 1) {
                        val ip = item.optString("data", "").trim()
                        if (ip.isNotBlank()) {
                            out += InetAddress.getByName(ip)
                        }
                    }
                }
                out
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
