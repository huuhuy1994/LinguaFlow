package com.linguaflow.app.core.data

/** Một ô trong từ điển tranh của bé: tranh, từ tiếng Anh, phiên âm và nghĩa. */
data class PictureWord(val art: String, val en: String, val ipa: String, val vi: String)

class PictureGroup(val id: String, val titleVi: String, val titleEn: String, val cover: String, val color: Int, table: String) {
    val words: List<PictureWord> = table.trim().lines().map { line ->
        val f = line.trim().split('|')
        PictureWord(f[0], f[1], f[2], f[3])
    }
}

/**
 * Từ điển tranh cho bé: chỉ gồm từ có tranh vẽ riêng, chia thành nhóm quen thuộc.
 * Mỗi dòng là: tên tranh | từ tiếng Anh | phiên âm | nghĩa.
 */
object PictureDictionary {
    val groups: List<PictureGroup> = listOf(
        PictureGroup("animals", "Con vật", "Animals", "lion", 1, """
            cat|cat|/kæt/|con mèo
            dog|dog|/dɒɡ/|con chó
            rabbit|rabbit|/ˈræbɪt/|con thỏ
            hen|hen|/hen/|gà mái
            duck|duck|/dʌk/|con vịt
            cow|cow|/kaʊ/|con bò
            pig|pig|/pɪɡ/|con lợn
            horse|horse|/hɔːs/|con ngựa
            sheep|sheep|/ʃiːp/|con cừu
            goat|goat|/ɡoʊt/|con dê
            frog|frog|/frɒɡ/|con ếch
            fish|fish|/fɪʃ/|con cá
            bird|bird|/bɜːd/|con chim
            bee|bee|/biː/|con ong
            butterfly|butterfly|/ˈbʌtəflaɪ/|con bướm
            ladybug|ladybug|/ˈleɪdibʌɡ/|bọ rùa
            ant|ant|/ænt/|con kiến
            dragonfly|dragonfly|/ˈdræɡənflaɪ/|chuồn chuồn
            caterpillar|caterpillar|/ˈkætəpɪlə/|sâu bướm
            monkey|monkey|/ˈmʌŋki/|con khỉ
            elephant|elephant|/ˈelɪfənt/|con voi
            lion|lion|/ˈlaɪən/|con sư tử
            tiger|tiger|/ˈtaɪɡə/|con hổ
            bear|bear|/beə/|con gấu
            panda|panda|/ˈpændə/|gấu trúc
            koala|koala|/koʊˈɑː.lə/|gấu koala
            kangaroo|kangaroo|/ˌkæŋ.ɡəˈruː/|chuột túi
            giraffe|giraffe|/dʒɪˈrɑːf/|hươu cao cổ
            zebra|zebra|/ˈzebrə/|ngựa vằn
            fox|fox|/fɒks/|con cáo
            owl|owl|/aʊl/|con cú
            parrot|parrot|/ˈpærət/|con vẹt
            penguin|penguin|/ˈpeŋɡwɪn/|chim cánh cụt
            whale|whale|/weɪl/|cá voi
            dolphin|dolphin|/ˈdɒlfɪn/|cá heo
            shark|shark|/ʃɑːk/|cá mập
            octopus|octopus|/ˈɒktəpəs/|con bạch tuộc
            jellyfish|jellyfish|/ˈdʒelifɪʃ/|con sứa
            crab|crab|/kræb/|con cua
            starfish|starfish|/ˈstɑːfɪʃ/|sao biển
            turtle|turtle|/ˈtɜːtl/|con rùa
            dinosaur|dinosaur|/ˈdaɪnəsɔː/|khủng long
        """),
        PictureGroup("animals2", "Thêm nhiều con vật", "More animals", "crocodile", 3, """
            mouse|mouse|/maʊs/|con chuột
            snake|snake|/sneɪk/|con rắn
            crocodile|crocodile|/ˈkrɒkədaɪl/|cá sấu
            snail|snail|/sneɪl/|ốc sên
            spider|spider|/ˈspaɪdə/|con nhện
            mosquito|mosquito|/məˈskiːtoʊ/|con muỗi
            beetle|beetle|/ˈbiːtl/|bọ cánh cứng
            cricket|cricket|/ˈkrɪkɪt/|con dế
            worm|worm|/wɜːm/|con giun
            scorpion|scorpion|/ˈskɔːpiən/|bọ cạp
            eagle|eagle|/ˈiːɡl/|đại bàng
            peacock|peacock|/ˈpiːkɒk/|con công
            ostrich|ostrich|/ˈɒstrɪtʃ/|đà điểu
            sparrow|sparrow|/ˈspæroʊ/|chim sẻ
            swan|swan|/swɒn/|thiên nga
            flamingo|flamingo|/fləˈmɪŋɡoʊ/|hồng hạc
            turkey|turkey|/ˈtɜːki/|gà tây
            crow|crow|/kroʊ/|con quạ
            rooster|rooster|/ˈruːstə/|gà trống
            duckling|duckling|/ˈdʌklɪŋ/|vịt con
            buffalo|buffalo|/ˈbʌfəloʊ/|con trâu
            donkey|donkey|/ˈdɒŋki/|con lừa
            camel|camel|/ˈkæml/|lạc đà
            llama|llama|/ˈlɑːmə/|lạc đà không bướu
            deer|deer|/dɪə/|con hươu
            moose|moose|/muːs/|nai sừng tấm
            wolf|wolf|/wʊlf/|chó sói
            leopard|leopard|/ˈlepəd/|con báo
            gorilla|gorilla|/ɡəˈrɪlə/|khỉ đột
            rhinoceros|rhinoceros|/raɪˈnɒsərəs/|tê giác
            hippopotamus|hippopotamus|/ˌhɪpəˈpɒtəməs/|hà mã
            squirrel|squirrel|/ˈskwɪrəl/|con sóc
            hedgehog|hedgehog|/ˈhedʒhɒɡ/|con nhím
            raccoon|raccoon|/rəˈkuːn/|gấu mèo
            skunk|skunk|/skʌŋk/|chồn hôi
            otter|otter|/ˈɒtə/|rái cá
            beaver|beaver|/ˈbiːvə/|hải ly
            sloth|sloth|/sloʊθ/|con lười
            bat|bat|/bæt/|con dơi
            lizard|lizard|/ˈlɪzəd/|thằn lằn
            chameleon|chameleon|/kəˈmiːliən/|tắc kè hoa
            seal|seal|/siːl/|hải cẩu
            seahorse|seahorse|/ˈsiːhɔːs/|cá ngựa
            clownfish|clownfish|/ˈklaʊnfɪʃ/|cá hề
            squid|squid|/skwɪd/|con mực
            lobster|lobster|/ˈlɒbstə/|tôm hùm
            shrimp|shrimp|/ʃrɪmp/|con tôm
        """),
        PictureGroup("food", "Đồ ăn", "Food", "strawberry", 3, """
            apple|apple|/ˈæpəl/|quả táo
            banana|banana|/bəˈnænə/|quả chuối
            orange|orange|/ˈɒrɪndʒ/|quả cam
            grape|grape|/ɡreɪp/|quả nho
            strawberry|strawberry|/ˈstrɔːbəri/|quả dâu tây
            watermelon|watermelon|/ˈwɔːtəmelən/|quả dưa hấu
            mango|mango|/ˈmæŋɡoʊ/|quả xoài
            pineapple|pineapple|/ˈpaɪnæpl/|quả dứa
            lemon|lemon|/ˈlemən/|quả chanh
            coconut|coconut|/ˈkoʊkənʌt/|quả dừa
            tomato|tomato|/təˈmɑːtoʊ/|quả cà chua
            carrot|carrot|/ˈkærət/|củ cà rốt
            potato|potato|/pəˈteɪtoʊ/|củ khoai tây
            onion|onion|/ˈʌnjən/|củ hành tây
            cabbage|cabbage|/ˈkæbɪdʒ/|bắp cải
            cucumber|cucumber|/ˈkjuːkʌmbə/|quả dưa chuột
            egg|egg|/eɡ/|quả trứng
            bread|bread|/bred/|bánh mì
            noodles|noodles|/ˈnuːdlz/|mì
            soup|soup|/suːp/|súp
            pizza|pizza|/ˈpiːtsə/|bánh pizza
            jam|jam|/dʒæm/|mứt
            cake|cake|/keɪk/|bánh ngọt
            chocolate|chocolate|/ˈtʃɒklət/|sô-cô-la
            ice_cream|ice cream|/aɪs kriːm/|kem
            yogurt|yogurt|/ˈjoʊɡət/|sữa chua
            milk|milk|/mɪlk/|sữa
            juice|juice|/dʒuːs/|nước ép
            water|water|/ˈwɔːtə/|nước
            banh_chung|banh chung|/bɑːn tʃʊŋ/|bánh chưng
            mooncake|mooncake|/ˈmuːn.keɪk/|bánh trung thu
        """),
        PictureGroup("food2", "Món ngon và rau quả", "More food", "hamburger", 2, """
            rice|rice|/raɪs/|cơm
            meat|meat|/miːt/|thịt
            cheese|cheese|/tʃiːz/|phô mai
            butter|butter|/ˈbʌtə/|bơ
            hamburger|hamburger|/ˈhæmbɜːɡə/|bánh hăm-bơ-gơ
            sandwich|sandwich|/ˈsænwɪtʃ/|bánh mì kẹp
            hot_dog|hot dog|/ˈhɒt dɒɡ/|bánh mì xúc xích
            fries|fries|/fraɪz/|khoai tây chiên
            salad|salad|/ˈsæləd/|rau trộn
            sushi|sushi|/ˈsuːʃi/|cơm cuộn sushi
            dumpling|dumpling|/ˈdʌmplɪŋ/|bánh sủi cảo
            curry|curry|/ˈkʌri/|cà ri
            pancake|pancake|/ˈpænkeɪk/|bánh kếp
            croissant|croissant|/ˈkwæsɒnt/|bánh sừng bò
            cookie|cookie|/ˈkʊki/|bánh quy
            doughnut|doughnut|/ˈdoʊnʌt/|bánh vòng
            cupcake|cupcake|/ˈkʌpkeɪk/|bánh kem nhỏ
            pie|pie|/paɪ/|bánh nướng nhân ngọt
            candy|candy|/ˈkændi/|kẹo
            lollipop|lollipop|/ˈlɒlipɒp/|kẹo mút
            popcorn|popcorn|/ˈpɒpkɔːn/|bỏng ngô
            honey|honey|/ˈhʌni/|mật ong
            tea|tea|/tiː/|trà
            coffee|coffee|/ˈkɒfi/|cà phê
            pear|pear|/peə/|quả lê
            peach|peach|/piːtʃ/|quả đào
            cherry|cherry|/ˈtʃeri/|quả anh đào
            kiwi|kiwi|/ˈkiːwiː/|quả ki-uy
            plum|plum|/plʌm/|quả mận
            melon|melon|/ˈmelən/|quả dưa lưới
            avocado|avocado|/ˌævəˈkɑːdoʊ/|quả bơ
            blueberry|blueberry|/ˈbluːbəri/|quả việt quất
            corn|corn|/kɔːn/|bắp ngô
            broccoli|broccoli|/ˈbrɒkəli/|súp lơ xanh
            mushroom|mushroom|/ˈmʌʃruːm/|cây nấm
            garlic|garlic|/ˈɡɑːlɪk/|củ tỏi
            pumpkin|pumpkin|/ˈpʌmpkɪn/|quả bí ngô
            eggplant|eggplant|/ˈeɡplænt/|cà tím
            lettuce|lettuce|/ˈletɪs/|rau xà lách
            pepper|pepper|/ˈpepə/|quả ớt chuông
            peanut|peanut|/ˈpiːnʌt/|hạt lạc
        """),
        PictureGroup("body", "Cơ thể và cảm xúc", "Body and feelings", "face", 2, """
            head|head|/hed/|đầu
            hair|hair|/heə/|tóc
            face|face|/feɪs/|khuôn mặt
            eye|eye|/aɪ/|mắt
            eyebrow|eyebrow|/ˈaɪbraʊ/|lông mày
            ear|ear|/ɪə/|tai
            nose|nose|/noʊz/|mũi
            mouth|mouth|/maʊθ/|miệng
            tongue|tongue|/tʌŋ/|lưỡi
            tooth|tooth|/tuːθ/|cái răng
            cheek|cheek|/tʃiːk/|má
            chin|chin|/tʃɪn/|cằm
            neck|neck|/nek/|cổ
            shoulder|shoulder|/ˈʃoʊldə/|vai
            arm|arm|/ɑːm/|cánh tay
            elbow|elbow|/ˈelboʊ/|khuỷu tay
            hand|hand|/hænd/|bàn tay
            finger|finger|/ˈfɪŋɡə/|ngón tay
            nail|nail|/neɪl/|móng tay
            tummy|tummy|/ˈtʌm.i/|bụng
            back|back|/bæk/|lưng
            leg|leg|/leɡ/|chân
            knee|knee|/niː/|đầu gối
            foot|foot|/fʊt/|bàn chân
            toe|toe|/toʊ/|ngón chân
            happy|happy|/ˈhæpi/|vui vẻ
            sad|sad|/sæd/|buồn
            angry|angry|/ˈæŋɡri/|tức giận
            scared|scared|/skeəd/|sợ hãi
            sleepy|sleepy|/ˈsliːpi/|buồn ngủ
            sick|sick|/sɪk/|bị ốm
            smile|smile|/smaɪl/|cười
            teeth|teeth|/tiːθ/|hàm răng
            lip|lips|/lɪps/|đôi môi
            beard|beard|/bɪəd/|râu
            moustache|mustache|/ˈmʌstæʃ/|ria mép
            wrist|wrist|/rɪst/|cổ tay
            ankle|ankle|/ˈæŋkl/|cổ chân
            fist|fist|/fɪst/|nắm đấm
            stomach|stomach|/ˈstʌmək/|dạ dày
            brain|brain|/breɪn/|bộ não
            bone|bone|/boʊn/|khúc xương
            skeleton|skeleton|/ˈskelɪtn/|bộ xương
            surprised|surprised|/səˈpraɪzd/|ngạc nhiên
            tired|tired|/ˈtaɪəd/|mệt
            hungry|hungry|/ˈhʌŋɡri/|đói bụng
            thirsty|thirsty|/ˈθɜːsti/|khát nước
            dizzy|dizzy|/ˈdɪzi/|chóng mặt
            headache|headache|/ˈhedeɪk/|đau đầu
        """),
        PictureGroup("people", "Gia đình và nghề", "People", "doctor", 0, """
            baby|baby|/ˈbeɪbi/|em bé
            boy|boy|/bɔɪ/|cậu bé
            mom|mom|/mɒm/|mẹ
            dad|dad|/dæd/|bố
            brother|brother|/ˈbrʌðər/|anh, em trai
            sister|sister|/ˈsɪstər/|chị, em gái
            grandma|grandma|/ˈɡræn.mɑː/|bà
            grandpa|grandpa|/ˈɡræn.pɑː/|ông
            aunt|aunt|/ɑːnt/|cô, dì
            uncle|uncle|/ˈʌŋkl/|chú, bác, cậu
            cousin|cousin|/ˈkʌzn/|anh chị em họ
            friend|friend|/frend/|người bạn
            teacher|teacher|/ˈtiːtʃə/|giáo viên
            doctor|doctor|/ˈdɒktə/|bác sĩ
            nurse|nurse|/nɜːs/|y tá
            dentist|dentist|/ˈdentɪst/|nha sĩ
            police|police|/pəˈliːs/|cảnh sát
            firefighter|firefighter|/ˈfaɪəfaɪtə/|lính cứu hỏa
            farmer|farmer|/ˈfɑːmə/|nông dân
            gardener|gardener|/ˈɡɑːr.dən.ər/|người làm vườn
            builder|builder|/ˈbɪl.dər/|thợ xây
            driver|driver|/ˈdraɪvə/|tài xế
            pilot|pilot|/ˈpaɪlət/|phi công
            astronaut|astronaut|/ˈæstrənɔːt/|phi hành gia
            chef|chef|/ʃef/|đầu bếp
            baker|baker|/ˈbeɪ.kər/|thợ làm bánh
            waiter|waiter|/ˈweɪtə/|nhân viên phục vụ
            barber|barber|/ˈbɑːr.bər/|thợ cắt tóc
            tailor|tailor|/ˈteɪ.lər/|thợ may
            mechanic|mechanic|/məˈkænɪk/|thợ máy
            postman|postman|/ˈpoʊstmən/|người đưa thư
            vet|vet|/vet/|bác sĩ thú y
            scientist|scientist|/ˈsaɪəntɪst/|nhà khoa học
            artist|artist|/ˈɑːtɪst/|họa sĩ
            painter|painter|/ˈpeɪn.tər/|thợ sơn
            singer|singer|/ˈsɪŋə/|ca sĩ
            dancer|dancer|/ˈdæn.sər/|vũ công
            photographer|photographer|/fəˈtɒɡrəfə/|nhiếp ảnh gia
            journalist|journalist|/ˈdʒɜːnəlɪst/|nhà báo
            librarian|librarian|/laɪˈbreəriən/|thủ thư
            author|author|/ˈɔːθə/|tác giả
            athlete|athlete|/ˈæθliːt/|vận động viên
            magician|magician|/məˈdʒɪʃn/|ảo thuật gia
            juggler|juggler|/ˈdʒʌɡlə/|người tung hứng
            acrobat|acrobat|/ˈækrəbæt/|diễn viên nhào lộn
            clown|clown|/klaʊn/|chú hề
            girl|girl|/ɡɜːl/|bé gái
            man|man|/mæn/|người đàn ông
            woman|woman|/ˈwʊmən/|người phụ nữ
            student|student|/ˈstjuːdnt/|học sinh, sinh viên
            judge|judge|/dʒʌdʒ/|thẩm phán
            sailor|sailor|/ˈseɪlə/|thủy thủ
            carpenter|carpenter|/ˈkɑːpəntə/|thợ mộc
            plumber|plumber|/ˈplʌmə/|thợ sửa ống nước
            hairdresser|hairdresser|/ˈheədresə/|thợ làm tóc
            florist|florist|/ˈflɒrɪst/|người bán hoa
            cleaner|cleaner|/ˈkliːnə/|cô lao công
            bride|bride|/braɪd/|cô dâu
            groom|groom|/ɡruːm/|chú rể
        """),
        PictureGroup("house", "Đồ trong nhà", "At home", "lamp", 6, """
            house|house|/haʊs/|ngôi nhà
            bed|bed|/bed/|cái giường
            bedroom|bedroom|/ˈbedruːm/|phòng ngủ
            kitchen|kitchen|/ˈkɪtʃɪn/|nhà bếp
            bathroom|bathroom|/ˈbɑːθruːm/|phòng tắm
            bathtub|bathtub|/ˈbɑːθtʌb/|bồn tắm
            sofa|sofa|/ˈsoʊfə/|ghế sofa
            table|table|/ˈteɪbl/|cái bàn
            chair|chair|/tʃeə/|cái ghế
            bench|bench|/bentʃ/|băng ghế
            lamp|lamp|/læmp/|cái đèn
            fan|fan|/fæn/|cái quạt
            television|television|/ˈtelɪvɪʒn/|ti vi
            phone|phone|/foʊn/|điện thoại
            clock|clock|/klɒk/|đồng hồ
            alarm_clock|alarm clock|/əˈlɑːrm klɒk/|đồng hồ báo thức
            candle|candle|/ˈkændl/|cây nến
            key|key|/kiː/|chìa khóa
            box|box|/bɒks/|cái hộp
            basket|basket|/ˈbɑːskɪt/|cái giỏ
            bag|bag|/bæɡ/|cặp sách
            shelf|shelf|/ʃelf/|kệ sách
            cup|cup|/kʌp/|cái cốc
            spoon|spoon|/spuːn/|cái thìa
            pot|pot|/pɒt/|cái nồi
            pan|pan|/pæn/|cái chảo
            soap|soap|/soʊp/|xà phòng
            shampoo|shampoo|/ʃæmˈpuː/|dầu gội
            towel|towel|/ˈtaʊəl/|khăn tắm
            toothbrush|toothbrush|/ˈtuːθbrʌʃ/|bàn chải đánh răng
            scissors|scissors|/ˈsɪz.ərz/|cái kéo
            umbrella|umbrella|/ʌmˈbrelə/|cái ô
        """),
        PictureGroup("tools", "Dụng cụ trong nhà", "Things we use", "hammer", 5, """
            door|door|/dɔː/|cửa ra vào
            window|window|/ˈwɪndoʊ/|cửa sổ
            stairs|stairs|/steəz/|cầu thang
            fridge|fridge|/frɪdʒ/|tủ lạnh
            stove|stove|/stoʊv/|bếp lò
            microwave|microwave|/ˈmaɪkrəweɪv/|lò vi sóng
            toaster|toaster|/ˈtoʊstə/|máy nướng bánh mì
            kettle|kettle|/ˈketl/|ấm đun nước
            vacuum|vacuum|/ˈvækjuːm/|máy hút bụi
            iron|iron|/ˈaɪən/|bàn là
            mirror|mirror|/ˈmɪrə/|cái gương
            bowl|bowl|/boʊl/|cái bát
            plate|plate|/pleɪt/|cái đĩa
            fork|fork|/fɔːk/|cái dĩa
            knife|knife|/naɪf/|con dao
            bottle|bottle|/ˈbɒtl/|cái chai
            broom|broom|/bruːm/|cái chổi
            bucket|bucket|/ˈbʌkɪt/|cái xô
            ladder|ladder|/ˈlædə/|cái thang
            hammer|hammer|/ˈhæmə/|cái búa
            saw|saw|/sɔː/|cái cưa
            screwdriver|screwdriver|/ˈskruːdraɪvə/|cái tua vít
            light_bulb|light bulb|/ˈlaɪt bʌlb/|bóng đèn
            plug|plug|/plʌɡ/|phích cắm điện
            drawer|chest of drawers|/ˌtʃest əv ˈdrɔːz/|tủ ngăn kéo
            curtain|curtain|/ˈkɜːtn/|rèm cửa
            rug|rug|/rʌɡ/|tấm thảm
            sink|sink|/sɪŋk/|bồn rửa
            shower|shower|/ˈʃaʊə/|vòi sen
            toilet|toilet|/ˈtɔɪlət/|bồn cầu
            radio|radio|/ˈreɪdioʊ/|đài phát thanh
            picture|picture|/ˈpɪktʃə/|bức tranh
        """),
        PictureGroup("school", "Đi học", "School", "pencil", 4, """
            classroom|classroom|/ˈklɑːsruːm/|lớp học
            book|book|/bʊk/|quyển sách
            reading|reading|/ˈriːdɪŋ/|đọc sách
            pencil|pencil|/ˈpensl/|bút chì
            crayon|crayon|/ˈkreɪ.ɒn/|bút sáp màu
            ruler|ruler|/ˈruːlə/|cái thước
            eraser|eraser|/ɪˈreɪsə/|cục tẩy
            glue|glue|/ɡluː/|hồ dán
            backpack|backpack|/ˈbækpæk/|ba lô
            palette|palette|/ˈpælət/|bảng pha màu
            painting|painting|/ˈpeɪntɪŋ/|vẽ tranh
            map|map|/mæp/|bản đồ
            calendar|calendar|/ˈkælɪndə/|lịch
            computer|computer|/kəmˈpjuːtə/|máy tính
            keyboard|keyboard|/ˈkiːbɔːd/|bàn phím
            puzzle|puzzle|/ˈpʌzl/|ghép hình
            blocks|blocks|/blɒks/|khối gỗ
            write|write|/raɪt/|viết
            school|school|/skuːl/|trường học
            desk|desk|/desk/|bàn học
            pen|pen|/pen/|bút mực
            notebook|notebook|/ˈnoʊtbʊk/|quyển vở
            blackboard|blackboard|/ˈblækbɔːd/|bảng đen
            dictionary|dictionary|/ˈdɪkʃənəri/|từ điển
            calculator|calculator|/ˈkælkjuleɪtə/|máy tính bỏ túi
            globe|globe|/ɡloʊb/|quả địa cầu
            telescope|telescope|/ˈtelɪskoʊp/|kính thiên văn
            microscope|microscope|/ˈmaɪkrəskoʊp/|kính hiển vi
            paintbrush|paintbrush|/ˈpeɪntbrʌʃ/|cọ vẽ
            stapler|stapler|/ˈsteɪplə/|cái dập ghim
            paperclip|paper clip|/ˈpeɪpə klɪp/|kẹp giấy
            abacus|abacus|/ˈæbəkəs/|bàn tính
        """),
        PictureGroup("clothes", "Quần áo", "Clothes", "shirt", 5, """
            shirt|shirt|/ʃɜːt/|áo sơ mi
            pants|pants|/pænts/|cái quần
            dress|dress|/dres/|cái váy
            skirt|skirt|/skɜːt/|váy ngắn
            jacket|jacket|/ˈdʒækɪt/|áo khoác
            raincoat|raincoat|/ˈreɪnkoʊt/|áo mưa
            scarf|scarf|/skɑːf/|khăn quàng cổ
            hat|hat|/hæt/|cái mũ
            helmet|helmet|/ˈhel.mət/|mũ bảo hiểm
            party_hat|party hat|/ˈpɑːr.ti hæt/|mũ sinh nhật
            crown|crown|/kraʊn/|vương miện
            cape|cape|/keɪp/|áo choàng
            mask|mask|/mɑːsk/|mặt nạ
            glasses|glasses|/ˈɡlɑːsɪz/|kính mắt
            socks|socks|/sɒks/|đôi tất
            shoes|shoes|/ʃuːz/|đôi giày
            boots|boots|/buːts/|đôi ủng
            swimsuit|swimsuit|/ˈswɪmsuːt/|đồ bơi
            costume|costume|/ˈkɒstjuːm/|trang phục
            cap|cap|/kæp/|mũ lưỡi trai
            top_hat|top hat|/ˌtɒp ˈhæt/|mũ chóp cao
            t_shirt|T-shirt|/ˈtiː ʃɜːt/|áo phông
            coat|coat|/koʊt/|áo khoác dài
            jeans|jeans|/dʒiːnz/|quần bò
            shorts|shorts|/ʃɔːts/|quần đùi
            pajamas|pajamas|/pəˈdʒɑːməz/|bộ đồ ngủ
            tie|tie|/taɪ/|cà vạt
            belt|belt|/belt/|thắt lưng
            gloves|gloves|/ɡlʌvz/|găng tay
            sunglasses|sunglasses|/ˈsʌnɡlɑːsɪz/|kính râm
            watch|watch|/wɒtʃ/|đồng hồ đeo tay
            necklace|necklace|/ˈnekləs/|dây chuyền
            ring|ring|/rɪŋ/|chiếc nhẫn
            earrings|earrings|/ˈɪərɪŋz/|hoa tai
            sneakers|sneakers|/ˈsniːkəz/|giày thể thao
            sandals|sandals|/ˈsændlz/|dép quai hậu
            slipper|slippers|/ˈslɪpəz/|dép đi trong nhà
        """),
        PictureGroup("vehicles", "Xe cộ", "Vehicles", "bus", 7, """
            car|car|/kɑː/|ô tô
            bus|bus|/bʌs/|xe buýt
            taxi|taxi|/ˈtæksi/|xe taxi
            bike|bike|/baɪk/|xe đạp
            scooter|scooter|/ˈskuː.tər/|xe tay ga
            train|train|/treɪn/|tàu hỏa
            subway|subway|/ˈsʌbweɪ/|tàu điện ngầm
            boat|boat|/boʊt/|thuyền
            ship|ship|/ʃɪp/|tàu thủy
            submarine|submarine|/ˌsʌb.məˈriːn/|tàu ngầm
            plane|plane|/pleɪn/|máy bay
            helicopter|helicopter|/ˈhelɪkɒptə/|trực thăng
            rocket|rocket|/ˈrɒkɪt/|tên lửa
            ambulance|ambulance|/ˈæmbjələns/|xe cứu thương
            fire_truck|fire truck|/faɪr trʌk/|xe cứu hỏa
            tow_truck|tow truck|/toʊ trʌk/|xe cứu hộ
            tractor|tractor|/ˈtræktə/|máy kéo
            traffic_light|traffic light|/ˈtræf.ɪk laɪt/|đèn giao thông
            traffic_cone|traffic cone|/ˈtræf.ɪk koʊn/|cọc giao thông
            crosswalk|crosswalk|/ˈkrɒs.wɔːk/|vạch qua đường
            bus_stop|bus stop|/bʌs stɒp/|trạm xe buýt
            gas_station|gas station|/ɡæs ˈsteɪ.ʃən/|trạm xăng
            bridge|bridge|/brɪdʒ/|cây cầu
            truck|truck|/trʌk/|xe tải
            motorbike|motorbike|/ˈmoʊtəbaɪk/|xe máy phân khối lớn
            minibus|minibus|/ˈmɪnibʌs/|xe buýt nhỏ
            van|van|/væn/|xe tải nhỏ
            jeep|jeep|/dʒiːp/|xe jeep
            tram|tram|/træm/|tàu điện
            steam_train|steam train|/ˈstiːm treɪn/|tàu hỏa hơi nước
            monorail|monorail|/ˈmɒnəreɪl/|tàu một ray
            sailboat|sailboat|/ˈseɪlboʊt/|thuyền buồm
            canoe|canoe|/kəˈnuː/|ca-nô chèo tay
            ferry|ferry|/ˈferi/|phà
            parachute|parachute|/ˈpærəʃuːt/|cái dù
            skateboard|skateboard|/ˈskeɪtbɔːd/|ván trượt
            wheelchair|wheelchair|/ˈwiːltʃeə/|xe lăn
            space_shuttle|space shuttle|/ˈspeɪs ʃʌtl/|tàu con thoi
        """),
        PictureGroup("nature", "Trời và cây", "Nature", "rainbow", 1, """
            sun|sun|/sʌn/|mặt trời
            sunny|sunny|/ˈsʌni/|có nắng
            cloud|cloud|/klaʊd/|đám mây
            cloudy|cloudy|/ˈklaʊdi/|nhiều mây
            rain|rain|/reɪn/|cơn mưa
            rainbow|rainbow|/ˈreɪnboʊ/|cầu vồng
            puddle|puddle|/ˈpʌdl/|vũng nước
            windy|windy|/ˈwɪndi/|có gió
            snowy|snowy|/ˈsnoʊi/|có tuyết
            snowman|snowman|/ˈsnoʊ.mæn/|người tuyết
            moon|moon|/muːn/|mặt trăng
            star|star|/stɑː/|ngôi sao
            earth|earth|/ɜːθ/|trái đất
            mountain|mountain|/ˈmaʊntən/|ngọn núi
            volcano|volcano|/vɒlˈkeɪnoʊ/|núi lửa
            lake|lake|/leɪk/|cái hồ
            island|island|/ˈaɪlənd/|hòn đảo
            forest|forest|/ˈfɒrɪst/|khu rừng
            tree|tree|/triː/|cái cây
            leaf|leaf|/liːf/|chiếc lá
            grass|grass|/ɡrɑːs/|cỏ
            flower|flower|/ˈflaʊə/|bông hoa
            sunflower|sunflower|/ˈsʌnflaʊə/|hoa hướng dương
            seed|seed|/siːd/|hạt giống
            garden|garden|/ˈɡɑːdn/|khu vườn
            fire|fire|/ˈfaɪə/|lửa
            hot|hot|/hɒt/|nóng
            cold|cold|/koʊld/|lạnh
            spring|spring|/sprɪŋ/|mùa xuân
            summer|summer|/ˈsʌmə/|mùa hè
            autumn|autumn|/ˈɔːtəm/|mùa thu
            winter|winter|/ˈwɪntə/|mùa đông
            morning|morning|/ˈmɔːnɪŋ/|buổi sáng
            noon|noon|/nuːn/|buổi trưa
            evening|evening|/ˈiːvnɪŋ/|buổi tối
            night|night|/naɪt/|ban đêm
            wave|wave|/weɪv/|con sóng
            snowflake|snowflake|/ˈsnoʊfleɪk/|bông tuyết
            lightning|lightning|/ˈlaɪtnɪŋ/|tia chớp
            tornado|tornado|/tɔːˈneɪdoʊ/|vòi rồng
            comet|comet|/ˈkɒmɪt/|sao chổi
            sunrise|sunrise|/ˈsʌnraɪz/|mặt trời mọc
            sunset|sunset|/ˈsʌnset/|mặt trời lặn
            pond|pond|/pɒnd/|cái ao
            rock|rock|/rɒk/|tảng đá
            branch|branch|/brɑːntʃ/|cành cây
            root|root|/ruːt/|rễ cây
            cactus|cactus|/ˈkæktəs/|cây xương rồng
            pine|pine tree|/ˈpaɪn triː/|cây thông
            bamboo|bamboo|/bæmˈbuː/|cây tre
            clover|clover|/ˈkloʊvə/|cỏ bốn lá
            rose|rose|/roʊz/|hoa hồng
            tulip|tulip|/ˈtjuːlɪp/|hoa tu-líp
        """),
        PictureGroup("play", "Chơi và nhạc", "Play", "kite", 2, """
            ball|ball|/bɔːl/|quả bóng
            football|football|/ˈfʊtbɔːl/|bóng đá
            basketball|basketball|/ˈbɑːskɪtbɔːl/|bóng rổ
            volleyball|volleyball|/ˈvɒlibɔːl/|bóng chuyền
            tennis|tennis|/ˈtenɪs/|quần vợt
            badminton|badminton|/ˈbædmɪntən/|cầu lông
            swimming|swimming|/ˈswɪmɪŋ/|bơi
            kite|kite|/kaɪt/|con diều
            doll|doll|/dɒl/|búp bê
            balloon|balloon|/bəˈluːn/|bóng bay
            slide|slide|/slaɪd/|cầu trượt
            jump_rope|jump rope|/dʒʌmp roʊp/|nhảy dây
            hopscotch|hopscotch|/ˈhɒpskɒtʃ/|nhảy lò cò
            hide_and_seek|hide and seek|/haɪd ænd siːk/|trốn tìm
            chess|chess|/tʃes/|cờ vua
            drum|drum|/drʌm/|trống
            piano|piano|/piˈænoʊ/|đàn piano
            guitar|guitar|/ɡɪˈtɑː/|đàn ghi-ta
            violin|violin|/ˌvaɪəˈlɪn/|đàn vi-ô-lông
            trumpet|trumpet|/ˈtrʌmpɪt/|kèn
            microphone|microphone|/ˈmaɪkrəfoʊn/|micrô
            tent|tent|/tent/|lều trại
            campfire|campfire|/ˈkæmpfaɪə/|lửa trại
            picnic|picnic|/ˈpɪknɪk/|dã ngoại
            gift|gift|/ɡɪft/|món quà
            party|party|/ˈpɑːti/|bữa tiệc
            fireworks|fireworks|/ˈfaɪəwɜːks/|pháo hoa
            baseball|baseball|/ˈbeɪsbɔːl/|bóng chày
            rugby|rugby|/ˈrʌɡbi/|bóng bầu dục
            hockey|hockey|/ˈhɒki/|khúc côn cầu
            golf|golf|/ɡɒlf/|đánh gôn
            boxing|boxing|/ˈbɒksɪŋ/|đấm bốc
            archery|archery|/ˈɑːtʃəri/|bắn cung
            surfing|surfing|/ˈsɜːfɪŋ/|lướt sóng
            gymnastics|gymnastics|/dʒɪmˈnæstɪks/|thể dục dụng cụ
            ski|skiing|/ˈskiːɪŋ/|trượt tuyết
            shuttlecock|shuttlecock|/ˈʃʌtlkɒk/|quả cầu
            spinning_top|spinning top|/ˈspɪnɪŋ tɒp/|con quay
            marbles|marbles|/ˈmɑːblz/|bi ve
            swing|swing|/swɪŋ/|xích đu
            carousel|carousel|/ˌkærəˈsel/|vòng xoay ngựa gỗ
            ferris_wheel|Ferris wheel|/ˈferɪs wiːl/|vòng đu quay
            video_game|video game|/ˈvɪdioʊ ɡeɪm/|trò chơi điện tử
            trophy|trophy|/ˈtroʊfi/|cúp vô địch
            medal|medal|/ˈmedl/|huy chương
            flute|recorder|/rɪˈkɔːdə/|sáo dọc
            saxophone|saxophone|/ˈsæksəfoʊn/|kèn sắc-xô-phôn
            trombone|trombone|/trɒmˈboʊn/|kèn trôm-bôn
            accordion|accordion|/əˈkɔːdiən/|đàn xếp
            harp|harp|/hɑːp/|đàn hạc
            bell|bell|/bel/|cái chuông
            headphones|headphones|/ˈhedfoʊnz/|tai nghe
        """),
        PictureGroup("fairy", "Cổ tích và lễ hội", "Fairy tales", "unicorn", 4, """
            king|king|/kɪŋ/|nhà vua
            queen|queen|/kwiːn/|nữ hoàng
            prince|prince|/prɪns/|hoàng tử
            princess|princess|/prɪnˈses/|công chúa
            knight|knight|/naɪt/|hiệp sĩ
            castle|castle|/ˈkɑːsl/|lâu đài
            dragon|dragon|/ˈdræɡən/|con rồng
            unicorn|unicorn|/ˈjuː.nɪ.kɔːrn/|kỳ lân
            fairy|fairy|/ˈfer.i/|cô tiên
            elf|elf|/elf/|yêu tinh
            witch|witch|/wɪtʃ/|phù thủy
            wizard|wizard|/ˈwɪz.ərd/|pháp sư
            giant|giant|/ˈdʒaɪ.ənt/|người khổng lồ
            mermaid|mermaid|/ˈmɜːr.meɪd/|nàng tiên cá
            pirate|pirate|/ˈpaɪrət/|cướp biển
            treasure|treasure|/ˈtreʒə/|kho báu
            treasure_map|treasure map|/ˈtreʒ.ər mæp/|bản đồ kho báu
            frog_prince|frog prince|/frɒɡ prɪns/|hoàng tử ếch
            magic_wand|magic wand|/ˈmædʒ.ɪk wɒnd/|đũa phép
            magic_carpet|magic carpet|/ˈmædʒ.ɪk ˈkɑːr.pɪt/|thảm bay
            crystal_ball|crystal ball|/ˈkrɪs.təl bɔːl/|quả cầu pha lê
            potion|potion|/ˈpoʊ.ʃən/|thuốc phép
            robot|robot|/ˈroʊbɒt/|rô-bốt
            santa|Santa|/ˈsæn.tə/|ông già Noel
            christmas|Christmas|/ˈkrɪsməs/|Giáng Sinh
            easter_eggs|easter eggs|/ˈiː.stər eɡz/|trứng Phục Sinh
            pumpkin_lantern|pumpkin lantern|/ˈpʌmp.kɪn ˈlæn.tərn/|đèn bí ngô
            lantern|lantern|/ˈlæntən/|đèn bão
            lion_dance|lion dance|/ˈlaɪən dɑːns/|múa lân
            tet|Tet|/tet/|Tết
            reindeer|reindeer|/ˈreɪn.dɪr/|tuần lộc
            sword|sword|/sɔːd/|thanh kiếm
            shield|shield|/ʃiːld/|cái khiên
            alien|alien|/ˈeɪliən/|người ngoài hành tinh
            vampire|vampire|/ˈvæmpaɪə/|ma cà rồng
            zombie|zombie|/ˈzɒmbi/|thây ma
            angel|angel|/ˈeɪndʒl/|thiên thần
            compass|compass|/ˈkʌmpəs/|la bàn
            anchor|anchor|/ˈæŋkə/|mỏ neo
            coin|coin|/kɔɪn/|đồng xu
            flag|flag|/flæɡ/|lá cờ
            christmas_tree|Christmas tree|/ˈkrɪsməs triː/|cây thông Nô-en
            birthday|birthday cake|/ˈbɜːθdeɪ keɪk/|bánh sinh nhật
            mailbox|mailbox|/ˈmeɪlbɒks/|hộp thư
            envelope|envelope|/ˈenvəloʊp/|phong bì
        """),
        PictureGroup("actions", "Bé làm gì?", "Actions", "jump", 3, """
            wake_up|wake up|/weɪk ʌp/|thức dậy
            wash_hands|wash hands|/wɒʃ hændz/|rửa tay
            eat_breakfast|eat breakfast|/iːt ˈbrekfəst/|ăn sáng
            go_to_school|go to school|/ɡoʊ tə skuːl/|đi học
            walk|walk|/wɔːk/|đi bộ
            run|run|/rʌn/|chạy
            jump|jump|/dʒʌmp/|nhảy
            climb|climb|/klaɪm/|leo trèo
            kick|kick|/kɪk/|đá bóng
            clap|clap|/klæp/|vỗ tay
            dance|dance|/dɑːns/|nhảy múa
            sit|sit|/sɪt/|ngồi
            stand|stand|/stænd/|đứng
            stretch|stretch|/stretʃ/|vươn vai
            drink|drink|/drɪŋk/|uống
            cooking|cooking|/ˈkʊkɪŋ/|nấu ăn
            sleep_bed|sleep|/sliːp/|ngủ
            dream|dream|/driːm/|mơ
            hug|hug|/hʌɡ/|ôm
            help|help|/help/|giúp đỡ
            share|share|/ʃeə/|chia sẻ
            see|see|/siː/|nhìn thấy
            hear|hear|/hɪə/|nghe thấy
            smell|smell|/smel/|ngửi thấy
            taste|taste|/teɪst/|nếm
            touch|touch|/tʌtʃ/|chạm vào
            fly|fly|/flaɪ/|bay
            eat|eat|/iːt/|ăn
            read|read|/riːd/|đọc
            draw|draw|/drɔː/|vẽ
            sing|sing|/sɪŋ/|hát
            cry|cry|/kraɪ/|khóc
            laugh|laugh|/lɑːf/|cười
            kiss|kiss|/kɪs/|hôn
            whisper|whisper|/ˈwɪspə/|nói thầm
            shout|shout|/ʃaʊt/|la hét
            sneeze|sneeze|/sniːz/|hắt hơi
            yawn|yawn|/jɔːn/|ngáp
            brush_teeth|brush teeth|/ˌbrʌʃ ˈtiːθ/|đánh răng
            push|push|/pʊʃ/|đẩy
            pull|pull|/pʊl/|kéo
            throw|throw|/θroʊ/|ném
            catch|catch|/kætʃ/|bắt lấy
            carry|carry|/ˈkæri/|xách
            wash|wash|/wɒʃ/|giặt
            cut|cut|/kʌt/|cắt
            dig|dig|/dɪɡ/|đào
            sew|sew|/soʊ/|khâu
            knit|knit|/nɪt/|đan len
            peel|peel|/piːl/|bóc vỏ
            pour|pour|/pɔː/|rót
            stir|stir|/stɜː/|khuấy
            bake|bake|/beɪk/|nướng bánh
            break|break|/breɪk/|làm vỡ
            skate|skate|/skeɪt/|trượt băng
            ride|ride|/raɪd/|cưỡi ngựa
        """)
    )

    private val kindByArt: Map<String, String> by lazy {
        val merged = mapOf("animals2" to "animals", "food2" to "food", "tools" to "house")
        groups.filter { it.id != "actions" }.flatMap { g -> g.words.map { it.art to (merged[g.id] ?: g.id) } }.toMap()
    }

    /** Loại của một tranh: con vật, đồ ăn, xe cộ…; null khi tranh không nằm trong từ điển tranh. */
    fun kindOf(art: String): String? = kindByArt[art]

    /** Tên đồ vật, con vật, người: những từ ghép được vào câu "The … is in the castle". */
    val nounsByArt: Map<String, PictureWord> by lazy {
        groups.filter { it.id !in setOf("body", "actions", "nature", "play") }.flatMap { it.words }.associateBy { it.art }
    }

    val totalWords: Int = groups.sumOf { it.words.size }

    fun group(id: String?): PictureGroup? = groups.firstOrNull { it.id == id }
}
