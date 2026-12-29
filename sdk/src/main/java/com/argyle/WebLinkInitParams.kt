package com.argyle

import org.json.JSONObject

internal object WebLinkInitParams {

    fun build(config: LinkConfig): String {
        val nativeSdkContext = listOfNotNull(
            "sdk" to "Android",
            config.wrapperSdk?.let { "wrapperSdk" to it }
        )
        @Suppress("DEPRECATION")
        val flowId = config.flowId ?: config.customizationId
        return listOfNotNull(
            config.apiHost
                ?.let { param("apiHost", quote(it)) }
                ?: param("sandbox", config.sandbox.toString()),
            config.userToken?.let { param("userToken", quote(it)) },
            config.connectUrl?.let { param("connectUrl", quote(it)) },
            flowId?.let { param("flowId", quote(it)) },
            config.items?.takeIf { it.isNotEmpty() }?.let { items ->
                param("items", items.joinToString(separator = ",", prefix = "[", postfix = "]") { quote(it) })
            },
            config.ddsConfig?.let { param("ddsConfig", quote(it)) },
            config.accountId?.let { param("accountId", quote(it)) },
            param("language", quote(config.language.name)),
            param(
                "nativeSdkContext",
                nativeSdkContext.joinToString(separator = ", ", prefix = "{", postfix = "}") { (key, value) ->
                    "$key: ${quote(value)}"
                }
            )
        ).joinToString(separator = "\n")
    }

    private fun param(key: String, value: String) = "$key: $value,"

    private fun quote(value: String): String = JSONObject.quote(value)
}
