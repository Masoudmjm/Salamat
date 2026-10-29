package ir.behpay.navigation

import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object Home : Route

    @Serializable
    data object Family : Route

    @Serializable
    data class MemberDetail(val profileId: String, val initialTabIndex: Int = 0) : Route

    @Serializable
    data object QuickTools : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object Onboarding : Route

    @Serializable
    data object AddProfile : Route

    @Serializable
    data class EditProfile(val profileId: String) : Route
}
