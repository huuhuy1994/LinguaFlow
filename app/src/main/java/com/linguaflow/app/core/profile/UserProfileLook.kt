package com.linguaflow.app.core.profile

import com.linguaflow.app.core.model.UserProfile

/** Trang phục và màu của Robot Lingua mà bé đã chọn. */
data class UserProfileLook(val accessory: String, val color: String)

val UserProfile.look: UserProfileLook get() = UserProfileLook(equippedAccessory, robotColorId)

/** Tên để Lingua gọi bé. Hồ sơ cũ mang tên mặc định như "Bé 4–6 tuổi" thì chỉ gọi là "bé", nghe tự nhiên hơn. */
val com.linguaflow.app.core.model.UserProfile.callName: String
    get() = if (Regex("^Bé \\d+.*tuổi$").matches(name.trim())) "bé" else name
