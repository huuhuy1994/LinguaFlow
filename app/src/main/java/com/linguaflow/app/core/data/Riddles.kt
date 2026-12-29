package com.linguaflow.app.core.data

/** Câu đố của Lingua: mỗi câu có ba tranh, chỉ một tranh đúng. */
class Riddle(val en: String, val vi: String, val art: String, val answer: String, val others: List<String>) {
    val pictures: List<String> get() = (others + art)
}

object Riddles {
    val all: List<Riddle> = """
        What says "Meow"?|Con gì kêu "meo meo"?|cat|A cat!|dog duck
        What says "Woof, woof"?|Con gì sủa "gâu gâu"?|dog|A dog!|cat cow
        What says "Moo"?|Con gì kêu "ụm bò"?|cow|A cow!|sheep pig
        What says "Quack, quack"?|Con gì kêu "cạp cạp"?|duck|A duck!|frog hen
        What has a very long neck?|Con gì có cái cổ rất dài?|giraffe|A giraffe!|elephant bear
        What has a long nose called a trunk?|Con gì có cái vòi dài?|elephant|An elephant!|lion monkey
        What has black and white stripes?|Con gì có sọc đen trắng?|zebra|A zebra!|horse tiger
        What hops and has long ears?|Con gì nhảy và có đôi tai dài?|rabbit|A rabbit!|fish turtle
        What makes honey?|Con gì làm ra mật ong?|bee|A bee!|butterfly bird
        What carries its house on its back?|Con gì cõng nhà trên lưng?|turtle|A turtle!|frog rabbit
        What yellow fruit do monkeys love?|Quả gì màu vàng mà khỉ rất thích?|banana|A banana!|strawberry grape
        What flies to space?|Cái gì bay vào vũ trụ?|rocket|A rocket!|bus boat
        What do you use in the rain?|Trời mưa thì dùng cái gì?|umbrella|An umbrella!|lamp chair
        What do you brush your teeth with?|Con đánh răng bằng cái gì?|toothbrush|A toothbrush!|spoon pencil
        What shines at night?|Cái gì sáng trên trời ban đêm?|moon|The moon!|sun tree
        What puts out fires?|Xe nào đi chữa cháy?|fire_truck|A fire truck!|taxi bike
        What tells you the time?|Cái gì cho con biết mấy giờ?|clock|A clock!|cup ball
        What is cold and sweet?|Món gì vừa lạnh vừa ngọt?|ice_cream|Ice cream!|soup bread
    """.trim().lines().map { line ->
        val f = line.trim().split('|')
        Riddle(f[0], f[1], f[2], f[3], f[4].split(' '))
    }
}
