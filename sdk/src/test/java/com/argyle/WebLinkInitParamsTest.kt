package com.argyle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebLinkInitParamsTest {

    @Test
    fun build_withSandboxAndDefaults() {
        val params = WebLinkInitParams.build(LinkConfig(userToken = "token", sandbox = true))
        assertEquals(
            """
            sandbox: true,
            userToken: "token",
            language: "EN",
            nativeSdkContext: {sdk: "Android"},
            """.trimIndent(),
            params
        )
    }

    @Test
    fun build_prefersApiHostAndAddsOptionalParams() {
        val config = LinkConfig(userToken = "token", sandbox = true).apply {
            apiHost = "https://api.example.com"
            flowId = "flow"
            items = listOf("item_1", "item_2")
            accountId = "account"
            ddsConfig = "dds"
            connectUrl = "connect"
            language = Language.ES
            wrapperSdk = "Flutter"
        }
        val params = WebLinkInitParams.build(config)
        assertFalse(params.contains("sandbox"))
        assertTrue(params.contains("""apiHost: "https://api.example.com","""))
        assertTrue(params.contains("""items: ["item_1","item_2"],"""))
        assertTrue(params.contains("""flowId: "flow","""))
        assertTrue(params.contains("""language: "ES","""))
        assertTrue(params.contains("""nativeSdkContext: {sdk: "Android", wrapperSdk: "Flutter"},"""))
    }

    @Test
    fun build_escapesQuotes() {
        val params = WebLinkInitParams.build(LinkConfig(userToken = "a'b\"c", sandbox = true))
        assertTrue(params.contains("""userToken: "a'b\"c","""))
    }

    @Test
    fun build_skipsEmptyItems() {
        val config = LinkConfig(userToken = "token", sandbox = true).apply { items = emptyList() }
        assertFalse(WebLinkInitParams.build(config).contains("items"))
    }
}
