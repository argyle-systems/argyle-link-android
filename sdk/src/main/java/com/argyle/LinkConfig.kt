package com.argyle

import org.json.JSONArray
import org.json.JSONObject

data class LinkConfig(
    val userToken: String?,
    val sandbox: Boolean
) {

    @Deprecated(message = "The use of `linkKey` has been discontinued. `LinkConfig` can now be initialized without it.")
    constructor(
        linkKey: String,
        userToken: String,
        sandbox: Boolean,
    ) : this(userToken = userToken, sandbox = sandbox)

    var connectUrl: String? = null
    var language: Language = Language.EN
    var items: List<String>? = null
    var accountId: String? = null
    @Deprecated(message = "Use flowId instead")
    var customizationId: String? = null
    var flowId: String? = null
    var ddsConfig: String? = null

    // CALLBACKS

    var onCantFindItemClicked: ((String) -> Unit)? = null
    var onAccountCreated: ((AccountData) -> Unit)? = null
    var onAccountConnected: ((AccountData) -> Unit)? = null
    var onAccountRemoved: ((AccountData) -> Unit)? = null
    var onAccountError: ((AccountData) -> Unit)? = null
    var onDDSSuccess: ((AccountData) -> Unit)? = null
    var onDDSError: ((AccountData) -> Unit)? = null
    var onFormSubmitted: ((FormData) -> Unit)? = null
    var onDocumentsSubmitted: ((FormData) -> Unit)? = null
    var onError: ((LinkError) -> Unit)? = null
    var onClose: (() -> Unit)? = null
    var onTokenExpired: (((String) -> Unit) -> Unit)? = null
    @Deprecated(message = "This is never called since the manual verification button navigates to doc upload now")
    var onExitIntroClicked: (() -> Unit)? = null
    var onUIEvent: ((UIEvent) -> Unit)? = null

    // undocumented properties which should not necessary be backwards compatible
    var apiHost: String? = null
    var wrapperSdk: String? = null
    var internalConfig: Internal? = null

    data class Internal(
        val webLinkScriptUrl: String? = null
    )

    companion object {
        private const val keyUserToken = "userToken"
        private const val keyApiHost = "apiHost"
        private const val keySandbox = "sandbox"
        private const val keyCustomizationId = "customizationId"
        private const val keyFlowId = "flowId"
        private const val keyItems = "items"
        private const val keyDdsConfig = "ddsConfig"
        private const val keyAccountId = "accountId"
        private const val keyOnCantFindItemClicked = "onCantFindItemClicked"
        private const val keyInternalConfig = "internalConfig"
        private const val keyWebLinkScriptUrl = "webLinkScriptUrl"

        fun fromJson(
            raw: String,
            onCantFindItemClickedIfSet: ((String) -> Unit)? = null
        ): LinkConfig {
            val configuration = JSONObject(raw)
            val config = LinkConfig(
                userToken = configuration.getString(keyUserToken),
                sandbox = configuration.optBoolean(keySandbox, true)
            )
            if (configuration.has(keyApiHost)) {
                config.apiHost = configuration.getString(keyApiHost)
            }
            if (configuration.has(keyCustomizationId)) {
                @Suppress("DEPRECATION")
                config.customizationId = configuration.getString(keyCustomizationId)
            }
            if (configuration.has(keyFlowId)) {
                config.flowId = configuration.getString(keyFlowId)
            }
            if (configuration.has(keyItems)) {
                val itemsArray: JSONArray? = configuration.optJSONArray(keyItems)
                config.items = itemsArray?.let { parseJsonElementsFromArray(it) }
            }
            if (configuration.has(keyAccountId)) {
                config.accountId = configuration.getString(keyAccountId)
            }
            if (configuration.has(keyDdsConfig)) {
                config.ddsConfig = configuration.getString(keyDdsConfig)
            }
            if (configuration.has(keyOnCantFindItemClicked)) {
                val isOnCantFindLinkItemClickedEnabled =
                    configuration.getBoolean(keyOnCantFindItemClicked)
                if (isOnCantFindLinkItemClickedEnabled) {
                    config.onCantFindItemClicked = onCantFindItemClickedIfSet
                }
            }
            configuration.optJSONObject(keyInternalConfig)?.let { internal ->
                config.internalConfig = Internal(
                    webLinkScriptUrl = internal.optString(keyWebLinkScriptUrl).takeIf { it.isNotEmpty() }
                )
            }
            return config
        }

        private fun parseJsonElementsFromArray(arrayToParse: JSONArray): List<String> {
            val tempList = mutableListOf<String>()
            for (i in 0 until arrayToParse.length()) {
                val excludeCategory: String = arrayToParse.getString(i)
                tempList.add(excludeCategory)
            }
            return tempList
        }
    }
}
