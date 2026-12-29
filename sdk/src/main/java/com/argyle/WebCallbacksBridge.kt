package com.argyle

import org.json.JSONObject

internal class WebCallbacksBridge(private val bridgeName: String) {

    private var _jsDefinitions = mutableListOf<String>()
    val jsDefinitions: List<String> = _jsDefinitions

    private var handlers = mutableMapOf<String, (JSONObject) -> Unit>()

    fun <T> addHandlerIfNeeded(
        name: String,
        callback: ((T) -> Unit)?,
        dataParser: (JSONObject) -> T
    ) {
        if (callback == null)
            return
        _jsDefinitions.add(
            "$name: (ev) => { window.$bridgeName.onCallbackHandle('$name', JSON.stringify(ev)) },"
        )
        handlers[name] = { callback(dataParser(it)) }
    }

    fun addHandlerIfNeeded(name: String, callback: (() -> Unit)?) {
        if (callback == null)
            return
        _jsDefinitions.add(
            "$name: () => { window.$bridgeName.onCallbackHandle('$name', JSON.stringify({})) },"
        )
        handlers[name] = { callback() }
    }

    fun addOnTokenExpiredHandlerIfNeeded(callback: (() -> Unit)?, updateFunc: String) {
        if (callback == null)
            return
        val name = "onTokenExpired"
        _jsDefinitions.add(
            """
            $name: (refreshToken) => {
                $updateFunc = refreshToken;
                window.$bridgeName.onCallbackHandle('$name', JSON.stringify({}))
            },
            """.trimIndent()
        )
        handlers[name] = { callback() }
    }

    fun handle(name: String, encodedData: String) {
        try {
            handlers[name]?.invoke(JSONObject(encodedData))
        } catch (_: Throwable) {}
    }

    companion object {
        fun build(
            bridgeName: String,
            config: LinkConfig,
            evalJavascript: (String) -> Unit
        ) =
            WebCallbacksBridge(bridgeName).apply {
                addHandlerIfNeeded(
                    name = "onAccountCreated",
                    callback = config.onAccountCreated,
                    dataParser = ::parseAccountData
                )
                addHandlerIfNeeded(
                    name = "onAccountConnected",
                    callback = config.onAccountConnected,
                    dataParser = ::parseAccountData
                )
                addHandlerIfNeeded(
                    name = "onAccountRemoved",
                    callback = config.onAccountRemoved,
                    dataParser = ::parseAccountData
                )
                addHandlerIfNeeded(
                    name = "onAccountError",
                    callback = config.onAccountError,
                    dataParser = ::parseAccountData
                )
                addHandlerIfNeeded(
                    name = "onDDSSuccess",
                    callback = config.onDDSSuccess,
                    dataParser = ::parseAccountData
                )
                addHandlerIfNeeded(
                    name = "onDDSError",
                    callback = config.onDDSError,
                    dataParser = ::parseAccountData
                )
                addHandlerIfNeeded(
                    name = "onUIEvent",
                    callback = config.onUIEvent,
                    dataParser = ::parseUiEvent
                )
                addHandlerIfNeeded(
                    name = "onError",
                    callback = config.onError,
                    dataParser = ::parseLinkError
                )
                addHandlerIfNeeded(
                    name = "onClose",
                    callback = config.onClose
                )
                addHandlerIfNeeded(
                    name = "onCantFindItemClicked",
                    callback = config.onCantFindItemClicked,
                    dataParser = ::parseItemNotFoundData
                )
                addHandlerIfNeeded(
                    name = "onExitIntroClicked",
                    callback = @Suppress("DEPRECATION") config.onExitIntroClicked
                )
                addHandlerIfNeeded(
                    name = "onFormSubmitted",
                    callback = config.onFormSubmitted,
                    dataParser = ::parseFormData
                )
                addHandlerIfNeeded(
                    name = "onDocumentsSubmitted",
                    callback = config.onDocumentsSubmitted,
                    dataParser = ::parseFormData
                )

                val jsTokenUpdateFunc = "window.argyleInterfaceOnTokenUpdate"
                val onTokenExpired = config.onTokenExpired?.let { onRefresh ->
                    {
                        onRefresh { newToken ->
                            evalJavascript("$jsTokenUpdateFunc(${JSONObject.quote(newToken)});")
                        }
                    }
                }
                addOnTokenExpiredHandlerIfNeeded(
                    callback = onTokenExpired,
                    updateFunc = jsTokenUpdateFunc
                )
            }
    }
}

private fun parseAccountData(body: JSONObject) =
    AccountData(
        accountId = body.getString("accountId"),
        userId = body.getString("userId"),
        itemId = body.getString("itemId")
    )

private fun parseLinkError(body: JSONObject): LinkError {
    val codeMap = mapOf(
        "invalid_user_token" to LinkError.Type.INVALID_USER_TOKEN,
        "expired_user_token" to LinkError.Type.EXPIRED_USER_TOKEN,
        "invalid_dds_config" to LinkError.Type.INVALID_DDS_CONFIG,
        "invalid_items" to LinkError.Type.INVALID_ITEMS,
        "callback_undefined" to LinkError.Type.CALLBACK_UNDEFINED,
        "card_issuer_unavailable" to LinkError.Type.CARD_ISSUER_UNAVAILABLE,
        "invalid_account_id" to LinkError.Type.INVALID_ACCOUNT_ID,
        "dds_not_supported" to LinkError.Type.DDS_NOT_SUPPORTED,
        "incompatible_dds_config" to LinkError.Type.INCOMPATIBLE_DDS_CONFIG,
        "excluded_item" to LinkError.Type.EXCLUDED_ITEM,
        "embedded_employer_inaccessible" to LinkError.Type.EMBEDDED_EMPLOYER_INACCESSIBLE
    )
    val type = body.getString("errorType")
    return LinkError(
        errorType = codeMap[type] ?: LinkError.Type.GENERIC,
        errorMessage = body.optString("errorMessage", ""),
        errorDetails = body.optString("errorDetails"),
    )
}

private fun parseFormData(body: JSONObject) =
    FormData(
        accountId = if (body.isNull("accountId")) "" else body.getString("accountId"),
        userId = body.getString("userId")
    )

private fun parseItemNotFoundData(body: JSONObject) =
    body.getString("search")

private fun parseUiEvent(body: JSONObject): UIEvent {
    val typedProperties = mutableMapOf<String, Any>()
    val properties = body.optJSONObject("properties")
    if (properties != null) {
        val keys = properties.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            typedProperties[key] = properties.get(key)
        }
    }

    return UIEvent(
        name = body.getString("name"),
        properties = typedProperties
    )
}
