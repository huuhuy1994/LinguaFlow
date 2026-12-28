package com.linguaflow.app.core.profile

import com.linguaflow.app.core.model.UserProfile

/** Trang phục và màu của Robot Lingua mà bé đã chọn. */
data class UserProfileLook(val accessory: String, val color: String)

val UserProfile.look: UserProfileLook get() = UserProfileLook(equippedAccessory, robotColorId)
