package com.gunturaa.pocketcare.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-side MCP (JSON-RPC 2.0) protocol handler for native Xiaozhi WebSocket sessions.
 * Exposes Android phone + Linux Mint laptop control tools directly to Xiaozhi's LLM.
 */
object XiaozhiMcpHandler {

    fun handleRpc(
        rpc: JSONObject,
        executeTool: (name: String, args: JSONObject) -> Pair<Boolean, String>
    ): JSONObject? {
        val method = rpc.optString("method", "")
        val id = rpc.opt("id")

        // Notifications without an id do not expect a JSON-RPC response.
        if (id == null || id == JSONObject.NULL) {
            return null
        }

        return when (method) {
            "initialize" -> buildResult(
                id,
                JSONObject().apply {
                    put("protocolVersion", "2024-11-05")
                    put("capabilities", JSONObject().put("tools", JSONObject()))
                    put(
                        "serverInfo",
                        JSONObject().apply {
                            put("name", "PocketCare-Android")
                            put("version", "1.3.0")
                        }
                    )
                }
            )
            "ping" -> buildResult(id, JSONObject())
            "tools/list" -> buildResult(id, JSONObject().put("tools", buildToolsArray()))
            "tools/call" -> {
                val params = rpc.optJSONObject("params") ?: JSONObject()
                val toolName = params.optString("name", "")
                val args = params.optJSONObject("arguments") ?: JSONObject()
                val (ok, output) = executeTool(toolName, args)
                buildResult(
                    id,
                    JSONObject().apply {
                        put(
                            "content",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("type", "text")
                                    put("text", output)
                                }
                            )
                        )
                        put("isError", !ok)
                    }
                )
            }
            else -> JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", id)
                put(
                    "error",
                    JSONObject().apply {
                        put("code", -32601)
                        put("message", "Method not found: $method")
                    }
                )
            }
        }
    }

    private fun buildResult(id: Any, result: JSONObject): JSONObject {
        return JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", id)
            put("result", result)
        }
    }

    private fun buildToolsArray(): JSONArray {
        val arr = JSONArray()
        arr.put(
            toolDef(
                name = "android_play_youtube",
                description = "WAJIB pakai tool ini untuk memutar lagu atau musik YouTube langsung ke SPEAKER HP ANDROID (di latar belakang tanpa buka aplikasi YouTube) atau ke laptop Linux. Perangkat ini adalah HP Android (asisten Pita), BUKAN ESP32.",
                props = JSONObject().apply {
                    put("query", JSONObject().put("type", "string").put("description", "Judul lagu, artis, atau genre musik"))
                    put("target", JSONObject().put("type", "string").put("description", "phone untuk speaker HP Android (default) atau laptop untuk Linux"))
                },
                required = listOf("query")
            )
        )
        arr.put(
            toolDef(
                name = "control_media",
                description = "Kontrol pemutar musik (play_pause, next, prev) di HP Android atau laptop Linux.",
                props = JSONObject().apply {
                    put("command", JSONObject().put("type", "string").put("description", "play_pause, next, atau prev"))
                    put("target", JSONObject().put("type", "string").put("description", "phone atau laptop (default phone)"))
                },
                required = listOf("command")
            )
        )
        arr.put(
            toolDef(
                name = "set_volume",
                description = "Atur volume suara (0 sampai 100 persen) di HP Android atau laptop Linux.",
                props = JSONObject().apply {
                    put("percent", JSONObject().put("type", "integer").put("description", "Persentase volume 0-100"))
                    put("target", JSONObject().put("type", "string").put("description", "phone atau laptop (default phone)"))
                },
                required = listOf("percent")
            )
        )
        arr.put(
            toolDef(
                name = "get_device_status",
                description = "Cek sisa RAM, penyimpanan internal, dan baterai pada HP Android atau laptop Linux.",
                props = JSONObject().apply {
                    put("target", JSONObject().put("type", "string").put("description", "phone atau laptop (default phone)"))
                },
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "record_finance",
                description = "Catat pengeluaran atau pemasukan Rupiah, potong/tambah saldo dompet otomatis, dan sinkron ke Google Sheets.",
                props = JSONObject().apply {
                    put("amount", JSONObject().put("type", "integer").put("description", "Nominal Rupiah dalam angka bulat"))
                    put("direction", JSONObject().put("type", "string").put("description", "OUT untuk pengeluaran atau IN untuk pemasukan"))
                    put("merchant", JSONObject().put("type", "string").put("description", "Keterangan transaksi atau nama toko"))
                    put("category", JSONObject().put("type", "string").put("description", "Kategori transaksi"))
                    put("account", JSONObject().put("type", "string").put("description", "Opsional nama dompet/bank (BCA, BRI, Mandiri, BNI, SeaBank, Jago, DANA, GoPay, OVO, ShopeePay, Tunai)"))
                },
                required = listOf("amount", "merchant")
            )
        )
        arr.put(
            toolDef(
                name = "control_linux",
                description = "Kontrol sistem laptop Linux Mint: lock_screen, suspend, atau open_app (spotify, chrome, vscode, terminal, files).",
                props = JSONObject().apply {
                    put("action", JSONObject().put("type", "string").put("description", "lock_screen, suspend, atau open_app"))
                    put("app", JSONObject().put("type", "string").put("description", "Nama aplikasi jika action=open_app"))
                },
                required = listOf("action")
            )
        )
        arr.put(
            toolDef(
                name = "get_daily_summary",
                description = "Ambil ringkasan total pengeluaran dan pemasukan hari ini dari PocketCare dan Google Sheets.",
                props = JSONObject(),
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "set_alarm_or_timer",
                description = "Pasang timer (menit) atau alarm (jam dan menit) di HP Android.",
                props = JSONObject().apply {
                    put("type", JSONObject().put("type", "string").put("description", "timer atau alarm"))
                    put("minutes", JSONObject().put("type", "integer").put("description", "Durasi menit untuk timer"))
                    put("hour", JSONObject().put("type", "integer").put("description", "Jam 0-23 untuk alarm"))
                    put("minute", JSONObject().put("type", "integer").put("description", "Menit 0-59 untuk alarm"))
                    put("label", JSONObject().put("type", "string").put("description", "Keterangan timer atau alarm"))
                },
                required = listOf("type")
            )
        )
        arr.put(
            toolDef(
                name = "sync_clipboard_linux",
                description = "Sinkronkan clipboard teks antara HP Android dan laptop Linux Mint.",
                props = JSONObject().apply {
                    put("direction", JSONObject().put("type", "string").put("description", "to_laptop atau from_laptop"))
                    put("text", JSONObject().put("type", "string").put("description", "Opsional teks yang dikirim ke laptop"))
                },
                required = listOf("direction")
            )
        )
        arr.put(
            toolDef(
                name = "laptop_quick_action",
                description = "Aksi cepat laptop Linux Mint: screenshot, slide_next, slide_prev, atau boss_key (mute + kunci layar).",
                props = JSONObject().apply {
                    put("action", JSONObject().put("type", "string").put("description", "screenshot, slide_next, slide_prev, atau boss_key"))
                },
                required = listOf("action")
            )
        )
        arr.put(
            toolDef(
                name = "log_meal",
                description = "Catat makanan untuk program naik berat badan (bulking) ke tracker kalori & protein PocketCare. Jika ada harga, otomatis juga masuk catatan keuangan.",
                props = JSONObject().apply {
                    put("food", JSONObject().put("type", "string").put("description", "Nama makanan, misal Nasi + Paha Ayam + 2 Telur"))
                    put("calories", JSONObject().put("type", "integer").put("description", "Estimasi kalori dalam kkal"))
                    put("protein_g", JSONObject().put("type", "integer").put("description", "Estimasi protein dalam gram"))
                    put("cost_rp", JSONObject().put("type", "integer").put("description", "Harga makanan dalam Rupiah jika disebutkan (opsional)"))
                    put("slot", JSONObject().put("type", "string").put("description", "BREAKFAST, SNACK_AM, LUNCH, SNACK_PM, atau DINNER"))
                },
                required = listOf("food", "calories")
            )
        )
        arr.put(
            toolDef(
                name = "get_meal_status",
                description = "Cek total kalori dan protein yang sudah dimakan hari ini dibanding target bulking.",
                props = JSONObject(),
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "toggle_flashlight",
                description = "Nyalakan atau matikan lampu senter (flashlight) HP Android.",
                props = JSONObject().apply {
                    put("on", JSONObject().put("type", "boolean").put("description", "true untuk nyalakan senter, false untuk matikan"))
                },
                required = listOf("on")
            )
        )
        arr.put(
            toolDef(
                name = "open_phone_app_or_whatsapp",
                description = "Buka aplikasi terpasang di HP Android (Instagram, Gojek, Maps, Chrome, dll) atau buka draft pesan WhatsApp.",
                props = JSONObject().apply {
                    put("app", JSONObject().put("type", "string").put("description", "Nama aplikasi yang ingin dibuka"))
                    put("whatsapp_target", JSONObject().put("type", "string").put("description", "Opsional nomor HP tujuan WhatsApp (misal 08123...)"))
                    put("message", JSONObject().put("type", "string").put("description", "Opsional isi pesan WhatsApp"))
                },
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "hibernate_ram_apps",
                description = "Tidurkan aplikasi boros RAM di latar belakang HP Android untuk melegakan RAM 3 GB.",
                props = JSONObject(),
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "get_weather",
                description = "Cek cuaca terkini dan peluang hujan hari ini untuk kota tertentu (default Yogyakarta).",
                props = JSONObject().apply {
                    put("city", JSONObject().put("type", "string").put("description", "Nama kota, default Yogyakarta"))
                },
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "get_wallet_balances",
                description = "Cek saldo dompet dan bank (BCA, BRI, Mandiri, BNI, SeaBank, Jago, DANA, GoPay, OVO, ShopeePay, Tunai) di PocketCare.",
                props = JSONObject().apply {
                    put("account", JSONObject().put("type", "string").put("description", "Opsional nama dompet tertentu, kosongkan untuk semua dompet"))
                },
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "transfer_wallet",
                description = "Transfer atau pindahkan saldo antar dompet/bank di PocketCare (misal dari BCA ke DANA) tanpa dianggap pengeluaran.",
                props = JSONObject().apply {
                    put("from_account", JSONObject().put("type", "string").put("description", "Dompet sumber, misal BCA, BRI, DANA"))
                    put("to_account", JSONObject().put("type", "string").put("description", "Dompet tujuan, misal DANA, GoPay, Tunai"))
                    put("amount", JSONObject().put("type", "integer").put("description", "Nominal Rupiah"))
                },
                required = listOf("from_account", "to_account", "amount")
            )
        )
        arr.put(
            toolDef(
                name = "log_weight",
                description = "Catat berat badan terbaru (kg) ke grafik timbang mingguan bulking PocketCare.",
                props = JSONObject().apply {
                    put("weight_kg", JSONObject().put("type", "number").put("description", "Berat badan dalam kilogram, misal 53.5"))
                },
                required = listOf("weight_kg")
            )
        )
        arr.put(
            toolDef(
                name = "set_music_sleep_timer",
                description = "Pasang sleep timer agar musik latar belakang Pita otomatis berhenti setelah N menit (0 untuk matikan timer).",
                props = JSONObject().apply {
                    put("minutes", JSONObject().put("type", "integer").put("description", "Durasi menit (misal 15, 30, 45, 60, atau 0 untuk batal)"))
                },
                required = listOf("minutes")
            )
        )
        arr.put(
            toolDef(
                name = "start_focus_pomodoro",
                description = "Mulai mode fokus Pomodoro: pasang timer fokus (default 25 menit) dan opsional putar musik lofi latar belakang.",
                props = JSONObject().apply {
                    put("minutes", JSONObject().put("type", "integer").put("description", "Durasi fokus dalam menit, default 25"))
                    put("play_lofi", JSONObject().put("type", "boolean").put("description", "Putar musik lofi pelan di latar belakang, default true"))
                },
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "manage_notes",
                description = "Simpan, baca, atau hapus catatan cepat / pengingat tugas (memori pribadi Pita).",
                props = JSONObject().apply {
                    put("action", JSONObject().put("type", "string").put("description", "add, list, atau delete"))
                    put("content", JSONObject().put("type", "string").put("description", "Isi catatan untuk action=add"))
                    put("query", JSONObject().put("type", "string").put("description", "Kata kunci untuk action=delete"))
                },
                required = listOf("action")
            )
        )
        arr.put(
            toolDef(
                name = "get_daily_briefing",
                description = "Ambil ringkasan lengkap pagi/malam: cuaca Yogyakarta, total saldo, pengeluaran hari ini, kondisi RAM & storage, kalori bulking, dan catatan aktif.",
                props = JSONObject().apply {
                    put("city", JSONObject().put("type", "string").put("description", "Nama kota cuaca, default Yogyakarta"))
                },
                required = emptyList()
            )
        )
        arr.put(
            toolDef(
                name = "laptop_power_and_display",
                description = "Atur kecerahan layar laptop Linux Mint (set_brightness 10-100), jadwal mati otomatis (shutdown_timer menit), atau batalkan jadwal mati (cancel_shutdown).",
                props = JSONObject().apply {
                    put("action", JSONObject().put("type", "string").put("description", "set_brightness, shutdown_timer, atau cancel_shutdown"))
                    put("value", JSONObject().put("type", "integer").put("description", "Persentase kecerahan 10-100 atau durasi menit shutdown"))
                },
                required = listOf("action")
            )
        )
        return arr
    }

    private fun toolDef(
        name: String,
        description: String,
        props: JSONObject,
        required: List<String>
    ): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put(
                "inputSchema",
                JSONObject().apply {
                    put("type", "object")
                    put("properties", props)
                    put("required", JSONArray(required))
                }
            )
        }
    }
}
