package com.argyle

data class LinkError(
    val errorType: Type,
    val errorMessage: String,
    val errorDetails: String? = null
) {
    enum class Type {
        @Deprecated(message = "Since the `linkKey` parameter has been deprecated, the `INVALID_LINK_KEY` error is now obsolete.")
        INVALID_LINK_KEY,
        INVALID_USER_TOKEN,
        INVALID_DDS_CONFIG,
        INVALID_ITEMS,
        INVALID_ACCOUNT_ID,
        CALLBACK_UNDEFINED,
        @Deprecated(message = "DDS Cards no longer supported")
        CARD_ISSUER_UNAVAILABLE,
        EXPIRED_USER_TOKEN,
        DDS_NOT_SUPPORTED,
        INCOMPATIBLE_DDS_CONFIG,
        @Deprecated(message = "Restrictions are now removed.")
        GIG_ITEMS_NOT_SUPPORTED,
        @Deprecated(message = "Restrictions are now removed.")
        BENEFITS_ITEMS_NOT_SUPPORTED,
        EXCLUDED_ITEM,
        EMBEDDED_EMPLOYER_INACCESSIBLE,
        GENERIC
    }
}