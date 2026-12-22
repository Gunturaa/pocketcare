package com.gunturaa.pocketcare

import com.gunturaa.pocketcare.core.XiaozhiMcpHandler
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XiaozhiMcpHandlerTest {

    @Test
    fun respondsToInitializeAndToolsList() {
        val initReq = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "initialize")
        }
        val initRes = XiaozhiMcpHandler.handleRpc(initReq) { _, _ -> true to "" }
        assertNotNull(initRes)
        assertEquals("PocketCare-Android", initRes!!.getJSONObject("result").getJSONObject("serverInfo").getString("name"))

        val listReq = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 2)
            put("method", "tools/list")
        }
        val listRes = XiaozhiMcpHandler.handleRpc(listReq) { _, _ -> true to "" }
        assertNotNull(listRes)
        val tools = listRes!!.getJSONObject("result").getJSONArray("tools")
        assertEquals(24, tools.length())
    }

    @Test
    fun invokesToolAndReturnsMcpTextContent() {
        val callReq = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 3)
            put("method", "tools/call")
            put(
                "params",
                JSONObject().apply {
                    put("name", "play_music")
                    put("arguments", JSONObject().put("query", "Tulus").put("target", "laptop"))
                }
            )
        }
        var invokedName = ""
        var invokedTarget = ""
        val callRes = XiaozhiMcpHandler.handleRpc(callReq) { name, args ->
            invokedName = name
            invokedTarget = args.getString("target")
            true to "Memutar Tulus di laptop"
        }

        assertEquals("play_music", invokedName)
        assertEquals("laptop", invokedTarget)
        assertNotNull(callRes)
        val result = callRes!!.getJSONObject("result")
        assertFalse(result.getBoolean("isError"))
        assertTrue(result.getJSONArray("content").getJSONObject(0).getString("text").contains("Tulus"))
    }
}
