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
                description = "Catat pengeluaran atau pemasukan Rupiah ke database lokal PocketCare dan sinkron ke Google Sheets.",
                props = JSONObject().apply {
                    put("amount", JSONObject().put("type", "integer").put("description", "Nominal Rupiah dalam angka bulat"))
                    put("direction", JSONObject().put("type", "string").put("description", "OUT untuk pengeluaran atau IN untuk pemasukan"))
                    put("merchant", JSONObject().put("type", "string").put("description", "Keterangan transaksi atau nama toko"))
                    put("category", JSONObject().put("type", "string").put("description", "Kategori transaksi"))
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
