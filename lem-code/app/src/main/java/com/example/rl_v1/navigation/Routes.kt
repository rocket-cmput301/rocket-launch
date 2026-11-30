package com.example.rl_v1.navigation

/** Names of the screens that aren't bottom tabs. Some need "/{id}" added to the end. */
object Routes {
    const val SELECT_DATES = "select_dates"                 // + "/{id}" (campsite id)
    const val RESERVATION_CONFIRMED = "reservation_confirmed" // + "/{id}" (reservation id)
    const val CAMPSITE_DETAILS = "campsite_details"         // + "/{id}" (campsite id)
    const val REVIEWS = "reviews"                           // + "/{id}" (campsite id)
    const val CAMPSITE_REGISTRATION = "campsite_registration"
    const val OWNER_CAMPSITES = "owner_campsites"
    const val OWNER_EDIT = "owner_edit"                     // + "/{id}" (campsite id)
    const val CONVERSATION = "conversation"                 // + "/{id}" (reservation id)
    const val FILTERS = "filters"
    const val CAMPSITE_SELECT = "campsite_select"
    const val LOTTERY_REGISTER = "lottery_register"
    const val LOTTERY_WAITLIST = "lottery_waitlist"
    const val LOTTERY_DETAILS = "lottery_details"
    const val LOTTERY_UPDATE = "lottery_update"
    const val LOTTERY_JOIN = "lottery_join"
    const val LOTTERY_ANNOUNCE = "lottery_announce"          // + "/{id}" (lottery id)
    const val SENT_NOTIFICATIONS = "sent_notifications"
    const val LOGIN = "login"
    const val SIGN_UP = "sign_up"
    const val PROFILE_PICTURE = "profile_picture"
    const val PERSONAL_INFORMATION = "personal_information"
    const val ACCESSIBILITY = "accessibility"
    const val WELCOME = "welcome"
    const val REGISTRATION = "registration"
    const val DEACTIVATED_ACCOUNT = "deactivated_account"
    const val ADMIN_PROFILES = "admin_profiles"
    const val ADMIN_CAMPSITES = "admin_campsites"
    const val ADMIN_IMAGES = "admin_images"
    const val ADMIN_RATINGS = "admin_ratings"
    const val ADMIN_NOTIFICATION_LOGS = "notification_logs"
    const val ADMIN_MESSAGE_LOGS = "message_logs"
}
