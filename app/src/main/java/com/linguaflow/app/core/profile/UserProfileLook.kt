package com.linguaflow.app.core.profile

import com.linguaflow.app.core.model.UserProfile

/** Trang phục và màu của Robot Lingua mà bé đã chọn. */
data class UserProfileLook(val accessory: String, val color: String)

val UserProfile.look: UserProfileLook get() = UserProfileLook(equippedAccessory, robotColorId)

/** Tên để Lingua gọi bé. Hồ sơ cũ mang tên mặc định như "Bé 4–6 tuổi" thì chỉ gọi là "bé", nghe tự nhiên hơn. */
val UserProfile.callName: String get() = if (hasDefaultName) "bé" else name

/** Tên hiện trên màn hình. Tên mặc định có ghi tuổi sẽ sai ngay khi bố mẹ đổi độ tuổi, nên không dùng. */
val UserProfile.displayName: String get() = if (hasDefaultName) "Bé yêu" else name

private val DEFAULT_NAME = Regex("^Bé \\d+.*tuổi$")
private val UserProfile.hasDefaultName: Boolean get() = DEFAULT_NAME.matches(name.trim())
