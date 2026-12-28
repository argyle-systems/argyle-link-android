package com.argyle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LinkConfigTest {

    @Test
    fun fromJson_readsPublicFields() {
        val config = LinkConfig.fromJson(
            """
            {
              "userToken": "token",
              "sandbox": false,
              "apiHost": "https://api.example.com",
              "flowId": "flow",
              "items": ["item_1", "item_2"],
              "accountId": "account",
              "ddsConfig": "dds"
            }
            """
        )
        assertEquals("token", config.userToken)
        assertEquals(false, config.sandbox)
        assertEquals("https://api.example.com", config.apiHost)
        assertEquals("flow", config.flowId)
        assertEquals(listOf("item_1", "item_2"), config.items)
        assertEquals("account", config.accountId)
        assertEquals("dds", config.ddsConfig)
        assertNull(config.internalConfig)
    }

    @Test
    fun fromJson_readsWebLinkScriptUrl() {
        val config = LinkConfig.fromJson(
            """{"userToken": "token", "internalConfig": {"webLinkScriptUrl": "https://link.example.com/argyle.web.js"}}"""
        )
        assertEquals("https://link.example.com/argyle.web.js", config.internalConfig?.webLinkScriptUrl)
    }

    @Test
    fun fromJson_setsCantFindCallbackOnlyWhenRequested() {
        val callback: (String) -> Unit = {}
        val withFlag = LinkConfig.fromJson("""{"userToken": "t", "onCantFindItemClicked": true}""", callback)
        val withoutFlag = LinkConfig.fromJson("""{"userToken": "t"}""", callback)
        assertNotNull(withFlag.onCantFindItemClicked)
        assertNull(withoutFlag.onCantFindItemClicked)
    }

    @Test
    fun baseUrl_isTheScriptOrigin() {
        assertEquals("https://plugin.argyle.com/", WebLinkActivity.baseUrlOf(WebLinkActivity.DEFAULT_SCRIPT_URL))
        assertEquals("http://localhost:8080/", WebLinkActivity.baseUrlOf("http://localhost:8080/dist/argyle.web.js"))
    }
}
