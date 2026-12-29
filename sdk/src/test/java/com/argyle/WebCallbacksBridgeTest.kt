package com.argyle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebCallbacksBridgeTest {

    @Test
    fun definesOnlySetCallbacks() {
        val config = LinkConfig(userToken = "token", sandbox = true).apply {
            onAccountConnected = {}
            onClose = {}
        }
        val bridge = WebCallbacksBridge.build("Bridge", config) {}
        assertEquals(2, bridge.jsDefinitions.size)
        assertTrue(bridge.jsDefinitions[0].startsWith("onAccountConnected:"))
        assertTrue(bridge.jsDefinitions[1].startsWith("onClose:"))
    }

    @Test
    fun handle_parsesAccountData() {
        var received: AccountData? = null
        val config = LinkConfig(userToken = "token", sandbox = true).apply {
            onAccountConnected = { received = it }
        }
        WebCallbacksBridge.build("Bridge", config) {}
            .handle("onAccountConnected", """{"accountId": "a", "userId": "u", "itemId": "i"}""")
        assertEquals(AccountData(accountId = "a", userId = "u", itemId = "i"), received)
    }

    @Test
    fun handle_mapsErrorTypes() {
        var received: LinkError? = null
        val config = LinkConfig(userToken = "token", sandbox = true).apply {
            onError = { received = it }
        }
        val bridge = WebCallbacksBridge.build("Bridge", config) {}
        bridge.handle("onError", """{"errorType": "expired_user_token", "errorMessage": "m"}""")
        assertEquals(LinkError.Type.EXPIRED_USER_TOKEN, received?.errorType)
        bridge.handle("onError", """{"errorType": "something_new"}""")
        assertEquals(LinkError.Type.GENERIC, received?.errorType)
    }

    @Test
    fun onTokenExpired_passesNewTokenBackToWebLink() {
        val evaluated = mutableListOf<String>()
        val config = LinkConfig(userToken = "token", sandbox = true).apply {
            onTokenExpired = { refresh -> refresh("new'token") }
        }
        WebCallbacksBridge.build("Bridge", config) { evaluated += it }
            .handle("onTokenExpired", "{}")
        assertEquals(listOf("window.argyleInterfaceOnTokenUpdate(\"new'token\");"), evaluated)
    }

    @Test
    fun handle_documentsSubmittedWithoutAccount() {
        var received: FormData? = null
        val config = LinkConfig(userToken = "token", sandbox = true).apply {
            onDocumentsSubmitted = { received = it }
        }
        WebCallbacksBridge.build("Bridge", config) {}
            .handle("onDocumentsSubmitted", """{"accountId": null, "userId": "u"}""")
        assertEquals(FormData(accountId = "", userId = "u"), received)
    }

    @Test
    fun page_closesNativelyWhenWebLinkFailsToLoad() {
        val html = java.io.File("src/main/assets/arg_web_link.html").readText()
        assertTrue(html.contains("// ARGYLE_INIT_PARAMS"))
        assertTrue(html.contains("""onerror="argyleCloseNatively("""))
        assertTrue(html.contains("typeof Argyle !== 'undefined'"))
        assertTrue(html.contains("window.ArgyleAndroidNativeSdkBridge"))
    }
}
