package com.linguaflow.app.core.engine

import kotlin.random.Random

/**
 * Luật chơi Săn kho báu. Tách riêng khỏi giao diện để kiểm thử được:
 * - Mỗi nhiệm vụ chỉ xong khi bé tìm ĐỦ mọi món đúng. Thiếu một món cũng chưa tính.
 * - Chạm sai mất một tim. Hết tim thì nhiệm vụ hỏng, không được tính và không có sao.
 * - Rương chỉ mở khi đủ [MISSIONS] nhiệm vụ đã xong.
 */
object TreasureHuntEngine {

    const val MISSIONS = 5
    const val HEARTS = 3

    /** [tags]: chắc chắn đúng. [maybe]: có thể cãi nhau được (cà chua là quả hay rau?), nên không đem ra làm món sai. */
    class Thing(val art: String, val en: String, val vi: String, val tags: Set<String>, val maybe: Set<String>)

    /** [many]: tên nhóm số nhiều, ví dụ "red things". */
    class Clue(val tag: String, val many: String, val vi: String)

    class Mission(val clue: Clue, val tiles: List<Thing>, val targets: List<Thing>) {
        val en: String get() = "Find ${targets.size} ${clue.many}!"
        val vi: String get() = "Tìm đủ ${targets.size} ${clue.vi}!"
        val praise: String get() = "You found ${targets.size} ${clue.many}!"
    }

    enum class Tap { RIGHT, WRONG, COMPLETE, FAILED, IGNORED }

    /** Một lượt làm nhiệm vụ. */
    class Play(val mission: Mission) {
        private val found = linkedSetOf<String>()
        private val missed = linkedSetOf<String>()
        val hearts: Int get() = HEARTS - missed.size
        val left: Int get() = mission.targets.size - found.size
        val complete: Boolean get() = left == 0
        val failed: Boolean get() = hearts <= 0
        val over: Boolean get() = complete || failed
        /** 2 sao khi không chạm sai lần nào, 1 sao khi có sai, chưa xong thì không có sao. */
        val stars: Int get() = if (!complete) 0 else if (missed.isEmpty()) 2 else 1

        fun isFound(art: String) = art in found
        fun isMissed(art: String) = art in missed
        fun isTarget(art: String) = mission.targets.any { it.art == art }

        fun tap(art: String): Tap {
            if (over || art in found || art in missed || mission.tiles.none { it.art == art }) return Tap.IGNORED
            if (isTarget(art)) { found += art; return if (complete) Tap.COMPLETE else Tap.RIGHT }
            missed += art
            return if (failed) Tap.FAILED else Tap.WRONG
        }
    }

    /**
     * Một nhiệm vụ mới, không trùng các nhóm trong [used].
     * Bé nhỏ: 6 tranh, tìm 2 món. Bé lớn: 9 tranh, tìm 3 món.
     */
    fun mission(young: Boolean, used: Set<String> = emptySet(), random: Random = Random.Default): Mission {
        val wanted = if (young) 2 else 3
        val total = if (young) 6 else 9
        val open = clues.filter { it.tag !in used && (!young || it.tag !in HARDER) }.ifEmpty { clues }
        val clue = open.random(random)
        val targets = things.filter { clue.tag in it.tags }.shuffled(random).take(wanted)
        val others = things.filter { clue.tag !in it.tags && clue.tag !in it.maybe }.shuffled(random).take(total - targets.size)
        return Mission(clue, (targets + others).shuffled(random), targets)
    }

    val clues: List<Clue> = listOf(
        Clue("red", "red things", "món màu đỏ"),
        Clue("yellow", "yellow things", "món màu vàng"),
        Clue("green", "green things", "món màu xanh lá"),
        Clue("blue", "blue things", "món màu xanh dương"),
        Clue("orange", "orange things", "món màu cam"),
        Clue("pink", "pink things", "món màu hồng"),
        Clue("purple", "purple things", "món màu tím"),
        Clue("brown", "brown things", "món màu nâu"),
        Clue("white", "white things", "món màu trắng"),
        Clue("animal", "animals", "con vật"),
        Clue("fruit", "fruits", "loại quả"),
        Clue("vegetable", "vegetables", "loại rau củ"),
        Clue("food", "things to eat", "món ăn được"),
        Clue("drink", "drinks", "thứ để uống"),
        Clue("clothes", "things to wear", "món để mặc hoặc đội"),
        Clue("vehicle", "vehicles", "loại xe, tàu hoặc máy bay"),
        Clue("fly", "things that can fly", "thứ biết bay"),
        Clue("sea", "sea animals", "con vật sống ở biển"),
        Clue("school", "school things", "đồ dùng học tập"),
        Clue("furniture", "pieces of furniture", "đồ nội thất"),
        Clue("toy", "toys", "món đồ chơi"),
        Clue("sky", "things in the sky", "thứ ở trên trời")
    )

    /** Nhóm có từ khó, chỉ hỏi bé từ 7 tuổi. */
    private val HARDER = setOf("furniture", "vehicle", "vegetable", "drink")

    /** Tên tranh | tiếng Anh | nghĩa | nhóm chắc chắn | nhóm không rõ. Màu lấy theo đúng tranh trong ứng dụng. */
    val things: List<Thing> = """
        cat|cat|con mèo|animal orange|food yellow brown
        dog|dog|con chó|animal|food yellow orange brown
        rabbit|rabbit|con thỏ|animal white|food orange
        duck|duck|con vịt|animal yellow|food fly sea toy blue orange
        cow|cow|con bò|animal|food white purple
        pig|pig|con lợn|animal pink|food
        horse|horse|con ngựa|animal brown|food vehicle green
        sheep|sheep|con cừu|animal white|food
        frog|frog|con ếch|animal green|food sea blue
        fish|fish|con cá|animal sea|food blue yellow orange
        bird|bird|con chim|animal blue fly|food sky
        bee|bee|con ong|animal fly|yellow sky food pink
        butterfly|butterfly|con bướm|animal fly|pink orange purple yellow blue sky food
        ladybug|ladybug|con bọ rùa|animal fly|red food green
        monkey|monkey|con khỉ|animal brown|food green yellow
        elephant|elephant|con voi|animal|food pink vehicle
        lion|lion|con sư tử|animal|food yellow orange brown
        tiger|tiger|con hổ|animal orange|food yellow
        bear|bear|con gấu|animal brown|food toy red
        panda|panda|gấu trúc|animal|food white green
        penguin|penguin|chim cánh cụt|animal|food fly sea blue white
        owl|owl|con cú|animal brown fly|food sky
        parrot|parrot|con vẹt|animal fly|food red blue yellow sky green
        whale|whale|cá voi|animal blue sea|food
        dolphin|dolphin|cá heo|animal blue sea|food
        shark|shark|cá mập|animal blue sea|food
        octopus|octopus|con bạch tuộc|animal purple sea|food pink blue
        crab|crab|con cua|animal red sea|food orange yellow blue
        turtle|turtle|con rùa|animal green sea|food blue
        giraffe|giraffe|hươu cao cổ|animal|food yellow orange brown
        zebra|zebra|ngựa vằn|animal|food white
        fox|fox|con cáo|animal orange|food brown
        apple|apple|quả táo|food fruit red|
        banana|banana|quả chuối|food fruit yellow|
        orange|orange|quả cam|food fruit orange|drink
        grape|grapes|chùm nho|food fruit purple|
        strawberry|strawberry|quả dâu tây|food fruit red|
        watermelon|watermelon|quả dưa hấu|food fruit|red green pink
        mango|mango|quả xoài|food fruit|orange yellow
        pineapple|pineapple|quả dứa|food fruit|yellow orange green
        lemon|lemon|quả chanh vàng|food fruit yellow|drink
        coconut|coconut|quả dừa|food brown|fruit drink white
        carrot|carrot|củ cà rốt|food vegetable orange|fruit
        tomato|tomato|quả cà chua|food red|fruit vegetable
        cucumber|cucumber|quả dưa chuột|food green vegetable|fruit
        cabbage|cabbage|bắp cải|food green vegetable|
        potato|potato|củ khoai tây|food brown vegetable|yellow
        onion|onion|củ hành tây|food vegetable|purple pink red
        broccoli|broccoli|súp lơ xanh|food green vegetable|blue
        corn|corn|bắp ngô|food yellow|vegetable fruit green orange
        bread|bread|bánh mì|food|brown yellow orange
        cake|cake|bánh kem|food|pink white
        pizza|pizza|bánh pizza|food|red yellow orange
        egg|egg|quả trứng|food|white yellow brown fruit red
        ice_cream|ice cream|cây kem|food|pink brown white drink
        noodles|noodles|bát mì|food|drink yellow brown white
        soup|soup|bát súp|food|drink orange yellow white
        chocolate|chocolate|sô cô la|food brown|drink
        milk|milk|sữa|drink|food white blue
        juice|orange juice|nước cam|drink orange|food fruit yellow
        water|water|nước|drink|food blue white
        shirt|shirt|cái áo|clothes red|
        dress|dress|cái váy|clothes pink|
        skirt|skirt|chân váy|clothes purple|pink
        pants|pants|cái quần|clothes blue|
        hat|hat|cái mũ|clothes|blue yellow
        socks|socks|đôi tất|clothes|pink yellow blue green
        shoes|shoes|đôi giày|clothes blue|white
        boots|boots|đôi ủng|clothes yellow|blue green
        scarf|scarf|cái khăn quàng|clothes|red white
        jacket|jacket|áo khoác|clothes|yellow blue orange
        raincoat|raincoat|áo mưa|clothes yellow|blue
        car|car|ô tô|vehicle red|toy
        bus|bus|xe buýt|vehicle yellow|toy orange school
        taxi|taxi|xe tắc xi|vehicle yellow|toy orange
        train|train|tàu hỏa|vehicle|toy red blue
        bike|bike|xe đạp|vehicle|toy blue green
        plane|plane|máy bay|vehicle fly|toy white blue sky
        helicopter|helicopter|máy bay trực thăng|vehicle fly|toy blue yellow sky
        boat|boat|cái thuyền|vehicle|toy sea red white brown blue
        rocket|rocket|tên lửa|fly|vehicle toy white red sky purple
        fire_truck|fire truck|xe cứu hỏa|vehicle red|toy
        ambulance|ambulance|xe cứu thương|vehicle|toy white red
        tractor|tractor|máy kéo|vehicle green|toy yellow
        pencil|pencil|cây bút chì|school|yellow orange toy
        book|book|quyển sách|school|toy white blue
        ruler|ruler|cây thước|school|yellow orange brown
        eraser|eraser|cục tẩy|school|pink blue brown
        scissors|scissors|cái kéo|school|green toy brown yellow
        crayon|crayons|bút màu|school|toy red orange yellow brown
        bag|school bag|cặp sách|school|blue yellow clothes red pink
        bed|bed|cái giường|furniture|brown
        chair|chair|cái ghế|furniture brown|school
        table|table|cái bàn|furniture brown|school
        sofa|sofa|ghế sô pha|furniture blue|
        sun|sun|mặt trời|sky yellow|fly orange toy blue
        moon|moon|mặt trăng|sky yellow|fly toy purple blue
        star|star|ngôi sao|sky yellow|fly toy purple blue
        cloud|cloud|đám mây|sky white|fly blue
        rainbow|rainbow|cầu vồng|sky|red orange yellow green blue purple pink white
        tree|tree|cái cây|green|red brown food fruit vegetable
        flower|flower|bông hoa|pink|red yellow green
        leaf|leaf|chiếc lá|green|vegetable food
        doll|doll|búp bê|toy|pink brown clothes
        ball|ball|quả bóng|toy|white red blue yellow orange fruit
        kite|kite|con diều|toy|fly sky red green yellow orange blue animal
        blocks|blocks|khối gỗ xếp hình|toy|red blue green yellow school
        balloon|balloons|bóng bay|toy|fly sky red blue yellow pink orange green purple
        umbrella|umbrella|cái ô|none|clothes red orange yellow green blue purple pink
        snowman|snowman|người tuyết|white|toy red orange animal
        cup|cup|cái cốc|blue|drink brown
        toothbrush|toothbrush|bàn chải đánh răng|blue|white
        television|television|cái ti vi|none|furniture brown toy
    """.trim().lines().map { line ->
        val f = line.trim().split('|')
        Thing(f[0], f[1], f[2], f[3].split(' ').filter { it.isNotBlank() }.toSet(), f[4].split(' ').filter { it.isNotBlank() }.toSet())
    }
}
