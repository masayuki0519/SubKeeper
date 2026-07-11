package com.subkeeper.app.ui.navigation

object Screen {
    const val LIST = "subscription_list"
    const val SELECT_SERVICE = "select_service"
    const val EDIT_ARG_ID = "id"
    const val EDIT_ROUTE = "subscription_edit?$EDIT_ARG_ID={$EDIT_ARG_ID}"
    const val NEW_SUBSCRIPTION_ID = -1L

    private const val DEEP_LINK_SCHEME = "subkeeper"

    /** 通知のPendingIntentから編集画面を開くためのディープリンクパターン。 */
    const val EDIT_DEEP_LINK_PATTERN = "$DEEP_LINK_SCHEME://$EDIT_ROUTE"

    fun editRoute(id: Long = NEW_SUBSCRIPTION_ID) = "subscription_edit?$EDIT_ARG_ID=$id"

    fun editDeepLinkUri(id: Long) = "$DEEP_LINK_SCHEME://${editRoute(id)}"
}
