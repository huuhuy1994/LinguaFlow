package com.linguaflow.app.core.data

/**
 * Tranh minh họa cho từng từ, do scripts/pictures/build_word_pictures.py tạo ra. Không sửa tay.
 *
 * [KEYS]: tên các tranh trong gói linguaflow_art_words_v97.zip.
 * [CLEAR]: những tranh bé nhìn là gọi được tên. Tranh có dấu "~" chỉ gợi ý nghĩa (ví dụ "vì", "thương lượng"),
 * nên không dùng để hỏi "đây là gì?".
 * [SAME]: những từ dùng chung tranh với từ khác, ghi "từ=tên tranh".
 */
object PictureWords {
    val KEYS: List<String> by lazy { K.split(' ').map { it.removeSuffix("~") } }
    val CLEAR: Set<String> by lazy { K.split(' ').filter { !it.endsWith("~") }.toHashSet() }
    val SAME: Map<String, String> by lazy { S.split(' ').associate { it.substringBefore('=') to it.substringAfter('=') } }

    private const val K =
        "abacus ability~ above~ absent~ academy~ accept~ access~ accessory~ accident~ accordion account~ accountant~ accurate~ achieve~ acorn across~ acting~ " +
        "action~ active~ actor~ actress~ add~ address~ adjective~ admit~ adult~ advance~ advanced~ adventure~ advertising~ advice~ aeroplane afraid~ after~ " +
        "aftershave~ again~ aged~ agency~ agent~ agree~ agreement~ ahead~ aid~ air_conditioner~ aircraft~ airplane airport~ alarm~ album~ alembic~ alien alive~ " +
        "all~ allergy~ alligator almond also~ altar~ altitude~ always~ amazing~ ambitious~ ambulance_driver~ american~ ancestor~ anchor and~ angel angel_wings~ " +
        "anger~ animal~ ankle anniversary~ annoyed~ another~ answer~ antelope antenna anxiety~ anxious~ apartment~ ape apologize~ app~ appeal~ appear~ " +
        "appetite~ appointment~ appropriate~ apricot april~ apron aquarium aquarius~ archery architect~ architecture~ argue~ argument~ aries~ armchair armed~ " +
        "army~ around~ arrest~ arrival~ art artichoke article~ ask~ asparagus assembly~ assistant~ asteroid~ astronomer~ at~ atlas~ atm~ atmosphere~ atom~ " +
        "attack~ attend~ attention~ attitude~ attorney~ attract~ attractive~ aubergine audio~ august~ automobile available~ avalanche~ avenue~ average~ avocado " +
        "avoid~ awake~ award~ away~ awesome~ awful~ awkward~ axe background~ backwards~ bacon bad~ badger bagel bake bakery~ bakery_shop~ balance~ balcony~ " +
        "balls~ bamboo ban~ band~ banjo bank_card~ banker~ banner bar~ bar_chart~ barbecue barcode bark barn base~ baseball basin bat bath bath_mat bathe~ " +
        "battery battery_charger~ battle~ bay~ beak bean beard beat~ beautiful~ beauty~ beaver because~ bedroom_lamp~ beef~ beehive bees~ beetle beetroot " +
        "before~ beggar~ behavior~ behind~ belief~ bell below~ belt bend~ berries~ berry best_friend~ bet~ between~ bib bible~ bicycle bicycle_helmet big_wheel " +
        "bikini billiards~ bingo~ biography~ biologist~ birthday bison bite~ bitter~ black~ black_flag~ black_hole blackbird blackboard bland~ bleach~ blender " +
        "bless~ blind~ blink~ blizzard~ block~ blood blood_pressure~ blood_test~ blossom blouse blow~ blue~ blueberry blusher~ boar board_game~ body~ boil~ " +
        "bolt~ bone bones~ bonfire bonus~ book_ends~ bookcase bookmark bookshelf bookshop~ boomerang boot border~ bored~ boredom~ boring~ born~ both~ bottle " +
        "bottom~ bounce~ bow bowl bowler bowling boxing boyfriend~ bracelet brain brake~ branch brand~ brave~ break breakdown~ breakfast breaking~ breath~ " +
        "breathe~ breeze~ brick bride bridle brief~ briefcase briefs bright~ brilliant~ bring~ british~ broccoli bronze~ brooch broom brown~ browser~ brush " +
        "brush_teeth bubble_bath~ bubble_gum bucket buckle bud budget~ buffalo bug build~ bull bulldog bumblebee bun bunch~ burn~ burning~ bush business~ " +
        "business_card~ businessman~ busy~ but~ butcher~ butcher_shop~ butter button buy~ cabin~ cabinet cable~ cactus cafe calculator calf~ call~ calm~ camel " +
        "camp campaign~ campus~ can~ canal~ cancel~ candidate~ candy canoe canteen~ canyon cap capital~ capricorn~ captain~ capture~ carbon~ card~ card_index~ " +
        "cardboard cardigan cards~ career~ careful~ carefully~ careless~ caretaker~ carnivore~ carousel carpenter carry carton cartoon~ cashew cashier~ " +
        "casserole cassette_tape cast~ catch category~ catholic~ caught~ cauliflower cautious~ cave~ ceiling celebrate~ celebration~ celeriac celery cell~ " +
        "cello center~ centipede century~ cereal ceremony~ certificate~ chain~ chalk chameleon champion~ chance~ chandelier change~ channel~ chapter~ charger " +
        "chase~ chat~ cheat~ checkers~ checkout~ checkup~ cheerful~ cheese cheesecake~ cheetah chemical~ chemist~ cherry chest chestnut chew chewing_gum chick " +
        "chickenpox~ chief~ child childhood~ children~ chili chimney chimp china~ chipmunk chisel choir~ chop~ chopsticks~ chosen~ christmas_tree church " +
        "cicada~ circus citizen~ city clam clamp class~ classic~ claw clay~ cleaner cleaning~ clear~ clever~ click~ cliff climate~ clinic~ clinical~ clipboard " +
        "close~ closely~ closer~ closing~ clothes~ clothing~ clover clownfish club~ coach coal~ coast~ coat cockatiel cockerel cockpit~ cockroach cocoa~ cod~ " +
        "coffee coffee_table coin coins~ colander collar colleague~ collect~ collection~ collision~ color~ colorful~ colour~ comb combat~ come~ comedy~ comet " +
        "comfortable~ comic~ command~ commander~ commercial~ committee~ communicate~ communication~ community~ company~ compare~ comparison~ compass complaint~ " +
        "complicated~ compliment~ composer~ computer_art~ computer_keyboard concept~ concert~ conclusion~ concrete~ cone conference~ confetti confident~ " +
        "confirm~ conflict~ confused~ congratulations~ connection~ consider~ constellation~ construction~ contact~ content~ contest~ continent~ contract~ " +
        "contrast~ control~ controller~ cook cookie cookies~ cool~ copy~ copyright~ coral~ corn corner~ cornflakes~ corporate~ correct~ cosmos~ cost~ " +
        "cottage_cheese cotton~ cough~ council~ count~ county~ couple~ coupon~ courage~ courgette court~ cover~ cracker cradle~ crane crawl crayfish crayons~ " +
        "cream~ create~ creation~ creative~ credit~ credit_card~ crescent crew~ crib cricket crime~ criminal~ crispy~ crocodile croissant crooked~ cross " +
        "crossing~ crossroads~ crouch~ crow crowd~ cruiser crunchy~ crush~ crutch crutches cry cub~ culture~ cupcake curiosity~ curious~ curly~ curly_hair~ " +
        "currency~ current~ curriculum~ curry cursor curtain cushion custard custom~ customer~ customer_service~ customs~ cut cute~ cutlery cutting~ " +
        "cutting_board cyberbullying~ cymbal daffodil dagger daily~ dam~ damage~ dancing danger~ dangerous~ dark~ data~ date~ daughter~ dawn~ day~ daydream~ " +
        "dead~ deadline~ deal~ death~ debt~ decade~ december~ decide~ decision~ decorate~ deep~ deeply~ deer defeat~ defense~ degree~ delete~ delicious~ " +
        "delivery~ delivery_truck demand~ democratic~ demon~ deodorant department~ department_store~ departure~ deposit~ depth~ descendant~ describe~ " +
        "description~ desert~ design~ designer~ desire~ desk desktop_computer dessert destination~ destroy~ detail~ detergent~ determined~ development~ device~ " +
        "diagnosis~ diagonal~ dial diary~ dictionary diet~ different~ difficult~ dig digital~ dinner diploma~ direction~ director~ disagree~ disappear~ " +
        "disappointed~ disaster~ discovery~ discuss~ discussion~ disease~ dishwasher display~ distance~ dive divide~ diving dizzy dj~ do~ dock~ document~ dodo " +
        "doe~ dollar~ domino~ donkey door double~ double_bed doughnut dove down~ download~ dozen~ drama~ draw drawer drawing~ drawing_pin drawn~ dressing_table " +
        "drill drinking~ drinks~ drip~ drive drizzle~ drone drop~ droplet~ drug~ drummer~ drums~ dry duckling duke~ dumpling dune~ duration~ dusk~ dust~ duty~ " +
        "dwarf dying~ eagle earache~ early~ earrings earwig easter~ easter_egg eastern~ easy~ eat eclipse~ economic~ economy~ ecosystem~ edition~ editor~ " +
        "education~ educational~ effect~ efficient~ effort~ eggplant eight~ eighteen~ eighth~ eighty~ election~ electric~ electric_guitar electrical~ " +
        "electrician~ electronic~ eleven~ email~ embarrassed~ emerald~ emergency~ emergency_exit emotional~ emperor~ empire~ employee~ empty encourage~ " +
        "encyclopedia~ enemy~ engine engineer~ engineering~ english~ enjoy~ enough~ enter~ entertainment~ entrepreneur~ entry~ envelope environment~ equal~ " +
        "equation~ equator~ equipment~ era~ error~ eruption~ escalator~ escape~ essential~ estate~ estimated_time~ evacuate~ event~ everyday~ everyone~ " +
        "evidence~ evil~ ewe exact~ exam~ example~ excellent~ exchange~ excited~ exciting~ excuse~ excuse_me~ exhausted~ existence~ exit~ expansion~ expense~ " +
        "experience~ expert~ explain~ explanation~ explore~ express~ expression~ extended~ extinct~ extreme~ eyebrows eyelash eyelid fabric~ faced~ fact~ " +
        "factory failure~ fair~ fairground~ faith~ fake~ fall~ family~ famous~ fantastic~ fantasy~ far~ fare~ farewell~ farm~ fashion~ fasten~ fat~ father~ " +
        "faucet favorite~ favourite~ fax_machine~ fear~ feather february~ fee~ feed~ feel~ feet female~ fence fencing fennel fern ferret ferris_wheel ferry " +
        "fever~ few~ fiction~ field~ fifteen~ fifth~ fifty~ fig fight~ fighting~ figure~ file~ fill~ film~ film_projector finance~ financial~ find~ finding~ " +
        "fine~ fingernail fingerprint~ fingers finish~ finished~ fire_alarm~ fire_engine fire_extinguisher firecracker firefly~ fireman~ fireplace firewood~ " +
        "firm~ first~ fish_and_chips fisherman~ fishing~ fist fit~ fitting_room~ five~ fix~ fixed~ flag flame~ flamingo flash~ flavor~ flea~ flight_attendant~ " +
        "flipper float~ floor floppy_disk florist flow~ flowerbed~ flu~ fluent~ flute flying~ flying_saucer~ foal~ focus~ fog~ foggy fold~ folder~ follow~ " +
        "follow_up~ fondue food~ force~ ford~ forearm forecast~ foreign~ forever~ forget~ forgive~ fork form~ formula~ fort~ fortune_cookie forty~ foundation~ " +
        "four~ fourteen~ fourth~ fraction~ france~ freedom~ freezer fresh~ friction~ fridge friendship~ fries frightened~ front~ frost~ frown~ fry frying_pan " +
        "fuel~ full~ fun~ function~ fund~ funnel funny~ fur~ furnished~ furniture gale~ gallery~ game~ gang~ gap~ garage garbage~ gardening~ garlic garnish~ " +
        "gas~ gate~ gear~ gemini~ gender~ generation~ generous~ gentle~ gentleman~ geography~ geologist~ get~ giggle~ ginger girl give~ glacier~ glad glance~ " +
        "glass glider glitter~ global~ global_warming~ globe gloves gnat go~ goal~ goblin~ goggles gold~ golden~ goldfish golf golf_club~ good~ good_luck~ " +
        "goods~ goose gooseberry gorilla government~ gown~ grab~ grade~ graduate~ grammar~ grandchild~ grandfather~ grandmother~ grandparent~ grandparents~ " +
        "grapefruit grapes grasshopper~ grate grateful~ grater green~ green_light~ green_salad greengrocer grief~ grill grin~ groom ground~ group~ grove~ " +
        "growing~ guard~ guess~ guest~ guide~ guilty~ guitarist~ gym gymnastics habitat~ hail~ hairdresser hairdryer hall~ halloween~ ham hamburger hammer " +
        "hamster handbag handsome~ hang~ hangar hanging hanoi~ happiness~ hard~ hardware~ hare harm~ harp harvest~ harvest_festival~ hatch~ hate~ have~ hay he~ " +
        "headache headband headboard heading~ headlamp headline~ headphone headphones headset~ headstone health~ hearing~ heart_attack~ heat~ heater~ heaven~ " +
        "heavy hedge hedgehog heel~ heels height~ helpful~ hemisphere~ heptagon herb herbivore~ here~ heron hexagon hibiscus hidden~ hide~ high~ high_chair~ " +
        "highest~ highway hike~ hiking~ hill~ hippopotamus historian~ historic~ historical~ history~ hit~ hockey hoe hoist~ hold~ holdall hole holiday~ " +
        "holidays~ hollow~ holly homework~ honest~ honey honeybee honor~ hoodie hoof hook hoover hop~ hope~ hopeful~ horn horrible~ horror~ hose host~ hostel~ " +
        "hot_dog hotel hotelier~ hound housing~ how~ how_many~ how_much~ hum~ human~ humble~ humid~ hundred~ hungry hunt hunter~ hunting~ husband hut hyacinth " +
        "hypothesis~ i~ ice iceberg icicle~ ideal~ identity~ if~ ignore~ iguana illegal~ imagine~ immediately~ impact~ important~ impossible~ impressive~ " +
        "improved~ improvement~ in~ income~ increase~ independence~ industrial~ infant~ infection~ infinity~ influence~ information~ ingredient~ inhaler " +
        "injured~ injury~ inn~ innocent~ insect~ insect_repellent~ insert~ inspired~ institute~ insurance~ intelligence~ interest~ interesting~ interior~ " +
        "internet~ intersection~ interview~ intestine into~ introduce~ invent~ inventor~ invest~ investigation~ investor~ invite~ iron islam~ islamic~ issue~ " +
        "it~ itchy~ itinerary~ ivy jaguar jail~ january~ japanese~ jar jaw jealous~ jeans jeep jelly jet~ jewel jewellery jewelry~ jewels~ job~ jog~ join~ " +
        "joke~ joker journal~ journey~ joyful~ joystick judge~ judo july~ june~ jungle~ jupiter jury~ karate kayak kebab keep~ kennel kettle kidney " +
        "killer_whale kilogram~ kilometer~ kimono kind~ kingdom~ kiosk~ kiss kitten~ kitty~ kiwi knife knit knitting knock~ knot~ know~ korean~ lab~ label~ " +
        "labor~ laboratory~ lacrosse~ ladder ladies~ ladle lady~ lagoon~ lamb~ lampshade landlord~ landslide~ lane~ language~ laptop large~ largest~ lasagne " +
        "last~ late~ latitude~ laugh laughter~ launch~ lava~ law~ lawn~ lawn_mower lawyer~ lazy~ lead~ leader~ leadership~ league~ learn~ learning~ lease~ " +
        "leather~ leave~ leaves ledger~ leek left~ legal~ legend~ lego lemonade lens lentil leo~ leopard lesson~ letter lettuce level~ license~ lid lie~ lift~ " +
        "light~ light_bulb light_switch~ light_year~ lighter~ lighthouse lightning lights~ like~ lily lime~ limit~ limousine~ line~ link~ linked~ lip lipstick " +
        "list~ listen~ liter~ literally~ literature~ little~ live~ liver lizard llama loan~ lobster location~ lock locker locomotive log lollipop loneliness~ " +
        "lonely~ long~ long_hair~ long_johns look~ loose~ lorry lose~ loss~ lost~ lot~ lotion~ lotus loud~ loudspeaker louse love~ lovely low~ lowest~ lucky~ " +
        "lunch lunchbox lunchtime~ lungs lyrics~ macaroni macaw mad~ magazine~ magic~ magnetic~ magnifying_glass mail~ mailbox maintain~ major~ make~ makeup~ " +
        "mall~ mammoth man management~ manager~ mansion~ maple marathon~ marbles march~ margarine marigold marinate~ marine~ marker market~ marketing~ " +
        "marriage~ married mars mascara mash~ masher mass~ massage~ massive~ master~ masterpiece~ match~ matches~ material~ math~ mathematician~ mattress " +
        "mauve~ maximum~ may~ mayonnaise mayor~ meadow~ meal measure~ meat medal medication~ medium~ meet~ meeting~ megaphone melon melt~ membership~ memo~ " +
        "memory~ men~ mend mention~ mercury~ merman mess~ metal~ meteor meter~ metro mew~ microbe~ microscope microwave middle~ mile~ mileage~ military~ " +
        "milky_way~ mind~ mine~ mini~ minibus mining~ minister~ ministry~ minus~ minute~ mirror miss~ missed_call~ mistake~ mistakes~ mistletoe " +
        "misunderstanding~ mitten mixed~ mixer mobile~ modern~ molecule~ moment~ money monorail monster month~ monthly~ mood~ moonlight~ moose mop moped more " +
        "mosque mosquito moss~ most~ motel~ moth mother~ motion~ motivated~ motorbike motorcycle motorway mount~ mouse moustache mouthwash~ move~ movie~ " +
        "moving~ much~ muesli mug multiply~ museum~ mushroom music~ musical~ musician muslim~ mussel must~ my~ mystery~ napkin nappy narwhal national_park~ " +
        "native~ nature~ naughty~ navy~ near~ nebula~ necklace need~ negative~ negotiate~ neighbor~ neighborhood~ nephew~ neptune nervous~ nest network~ never~ " +
        "new~ new_moon~ newborn~ news~ newt~ next~ next_to~ niece~ nightmare~ nights~ nine~ nineteen~ ninety~ ninth~ no~ no_problem~ nobody nod~ noise~ noisy~ " +
        "noodle northern~ nostril note~ notebook notes~ nothing~ notice_period~ noun~ novel~ novelist~ november~ now~ numb~ number~ nut oak oasis~ oats object~ " +
        "observation~ ocean~ octagon october~ odd~ odor~ of_course~ off~ offensive~ offer~ office~ officer~ offline~ ogre oil~ ointment old~ olive olive_oil " +
        "olympic~ omelet omelette on~ one~ online~ open~ operate~ opinion~ opportunity~ opposite~ optician~ option~ or~ orbit~ orca orchard~ orchestra~ orchid " +
        "order~ organization~ orphan~ ostrich otter out~ outdoors~ outfit~ outlet~ outside~ outstanding~ oval over~ overdue~ overwhelmed~ owner~ ox oxygen~ " +
        "oxygen_mask oyster ozone_layer pacific~ pack~ page~ pagoda paint paintbrush pair~ pajamas pancake panther paperclip parachute parallelogram~ paramedic " +
        "parcel~ parent~ parking~ parliament~ parsnip part~ partner~ passenger~ passion~ password~ pasta paste~ pastry path~ patient~ pattern~ pavement~ paw~ " +
        "pay~ payment~ pea peace~ peaceful~ peach peacock peak~ peanut peanut_butter pear pecan pedal~ pedestrian~ peel peeler pelican pen penalty~ " +
        "pencil_sharpener pencils~ peninsula pentagon people~ pepper percent~ percentage~ perfect~ perform~ performance~ performing_arts~ perfume perhaps~ " +
        "personality~ pet~ petal pharmacist~ philosophy~ phoenix~ photo~ photocopier photograph~ photography~ photos~ physicist~ pianist~ pickle pickup picture " +
        "pie pie_chart piece pier~ pigeon piggy_bank~ piglet~ pill pillow~ pine pink~ pisces~ pitch~ placard~ plain~ plan~ planets~ planning~ plant plantation~ " +
        "plaster~ plastic~ plate play~ player playground please~ pleased~ plenty~ pliers plough pluck~ plug plum plumber~ plumbing~ plunger plural~ plus~ pluto " +
        "pocket poet~ poetry~ point~ pointed~ polar_bear police_officer policy~ polite~ politics~ pollution~ pomegranate pond pony~ poodle pool~ poor~ popcorn " +
        "poppy popsicle popular~ population~ porcupine pork~ porpoise port~ portion~ portrait~ positive~ post~ postbox postcard~ poster~ potential~ pottery " +
        "poultry pour poverty~ powerful~ practice~ practise~ pram~ prawn pray~ prayer~ predator~ pregnant~ prehistoric~ prepare~ prescription~ present~ " +
        "presentation~ president~ pressure~ pretty~ pretzel previous~ prey~ principal~ print~ printer prison~ privacy~ private~ prize~ problem~ process~ " +
        "producer~ production~ professional~ profile~ profit~ programmer~ progress~ project~ promise~ pronunciation~ property~ protect~ protection~ protein~ " +
        "protest~ proud~ psychologist~ public~ publication~ puffer_fish~ puffin pull pumice_stone~ pumpkin pupil~ puppet puppy~ pure~ purple~ purse push put~ " +
        "puzzled~ quadrilateral~ quail quarter~ queue~ quick~ quilt quit~ quote~ raccoon racing~ racket~ radio radio_station~ radioactive~ radish railroad " +
        "railway~ raindrop~ rainforest~ raise~ raised~ raisin rake ram ramp rancher~ random~ range~ rank~ raspberry rat rattle~ ravioli ray~ razor reach~ read " +
        "ready~ receive~ recent~ recipe~ recognize~ recording~ recovery~ rectangle red~ reef~ referee~ refund~ register~ regret~ relationship~ relaxed~ " +
        "relieved~ religion~ religious~ remember~ remote remove~ rent~ rental~ repeat~ replacement~ reply~ report~ reporter~ represent~ representative~ " +
        "request~ reschedule~ research~ reserve~ resign~ resistance~ resolve~ respect~ respond~ response~ responsibility~ rest~ restaurant~ result~ resume~ " +
        "retail~ retired~ retirement~ reunion~ review~ revolution~ rewind~ rhinoceros rhombus~ rhubarb ribbon rice rich~ ride ridiculous~ riding right~ ring " +
        "rinse~ rise~ rising~ risk~ roadside_assistance~ roast robe robin rock rocket_ship rocking_chair roll~ rolling_pin roman~ romance~ romantic~ roof~ " +
        "room~ rooster root rose rotten~ round~ roundabout~ route~ row~ rowing royal~ rub~ rubber~ ruby rucksack rude~ rug rugby rugby_football~ rule~ runner " +
        "rural~ rush~ sack saddle sadness~ safari~ safe~ safety~ sagittarius~ sail sailboat sailor salad sale~ salmon~ salt~ salty~ salute~ same sample~ sand " +
        "sandal sandals sandpaper~ sandwich santa_claus sari satellite satsuma saturn sauce~ saucepan saucer sauna sauropod sausage sausage_roll savanna~ " +
        "saving~ savings~ saw saxophone say~ scar~ scarecrow scary~ scene~ schedule~ scheduled~ scheme~ scholarship~ school school_bag science~ scientific~ " +
        "scoop~ score~ scorpio~ scorpion screen_time~ screw screwdriver script~ scroll~ scrub~ sculptor~ sea~ seagull seahorse seal seat~ seat_belt seaweed~ " +
        "second~ secretary security~ see_you~ seedling select~ sell~ semester~ send~ senior~ sensitive~ sentence~ separate~ september~ serve~ server~ session~ " +
        "set~ settee setting~ seven~ seventeen~ seventh~ seventy~ sew sewing~ shade~ shadow~ shake~ shallow shamrock shape~ sharp~ sharpen~ shave~ she~ sheet~ " +
        "shelter~ shepherd~ shield shiny~ shipping~ shock~ shocked~ shoe shooting~ shooting_star~ shop shopkeeper~ shopping~ short shortcake shorts shout " +
        "shovel show~ shower shrew shrimp shuttlecock shy~ sieve sight~ sightseeing~ signpost silence~ silent~ silly~ silver~ simmer~ sing singular~ sink siren " +
        "site~ sitting six~ sixteen~ sixth~ sixty~ size~ skate skateboard skating skeleton sketch~ ski skier skill~ skin~ skip~ skull skunk sky skyscraper~ " +
        "sled sledge sleep~ sleeping sleeping_bag~ sleeve~ sleigh slice~ slipper slippery~ slope~ sloth slowly~ slug small_talk~ smart~ smith~ smoke~ " +
        "smoke_detector~ smooth~ smoothie snack~ snail snake sneak~ sneakers sneeze snore~ snorkel snow snowball~ snowboarding~ snowflake snowstorm~ so~ soccer " +
        "soccer_player~ society~ socket soda soft~ softball software~ solar~ solar_cell solar_system~ soldier~ solo~ solution~ solve~ some~ something~ " +
        "sometimes~ son~ song~ soon~ sore~ sorrow~ sort~ soul~ sound~ sour~ southern~ space~ space_shuttle spacecraft spade spaghetti spark~ sparkle~ sparkler~ " +
        "sparrow spatula speak~ speaker~ special~ species~ specimen~ speed~ spell~ spelling~ spend~ spicy~ spider spill spin~ spinach spinning_top spirit~ " +
        "splash~ split~ sponge spoonful~ sport~ spotty~ spray~ spread~ spring_roll sprinkle~ sprinkles squad~ square squeak~ squeeze~ squid squirrel stable " +
        "stadium staff~ stag stage~ stairs stairway~ stallion standard~ standard_lamp~ stapler stars~ start~ startup~ station statistics~ steak steal~ steam~ " +
        "steam_train steamer steel~ stem~ step~ stereo stethoscope sticky~ stink~ stir~ stoat stomach stomachache stone stool stop~ storage~ store~ story~ " +
        "stove straight~ strange~ stranger~ strategic~ strategy~ straw stream~ street strength~ stress~ stretcher strike~ string striped~ stroke~ strong~ " +
        "struck~ stubborn~ stuck~ student studio~ study~ stupa style~ subject~ subtract~ success~ suddenly~ suffer~ suffering~ sugar suggest~ suit suitcase " +
        "sum~ summit~ sunglasses sunrise sunset sunshine~ supply~ support~ suppose~ sure~ surface~ surfing surgery~ surprise~ surprised survey~ survive~ sushi " +
        "suspect~ swallow~ swamp~ swan sweet~ sweet_potato sweets~ swimming_pool swing swiss_roll sword symptom~ synagogue syringe syrup~ t_rex t_shirt tab~ " +
        "tablecloth tablet taco tadpole~ take~ take_care~ talent~ talk~ tall~ tambourine~ tangerine tape~ tape_recorder target~ tart tartan task~ taurus~ tax~ " +
        "taxi_driver~ tea teach teacup tear technical~ technique~ technologist~ technology~ teddy teddy_bear teenager~ teeth telephone telescope tell~ teller~ " +
        "temperature~ temple ten~ tenth~ termite~ terrible~ territory~ test~ testing~ text~ textbook~ thanksgiving~ that~ theatre~ them~ theme~ theme_park~ " +
        "theory~ therapy~ there~ these~ they~ thick~ thief~ thigh thin~ thing~ think~ third~ thirsty thirteen~ thirty~ this~ thorn~ those~ thousand~ thread " +
        "threat~ three~ throat throne~ through~ throw thunder thunderstorm~ ticket_machine~ tickle tide~ tidy tie tight~ tighten~ tights time~ timer tin " +
        "tin_foil tinsel tiny~ tip~ tired toad toast toaster today~ toddler~ toes toilet tomb tomorrow~ tongs toolbox toothache toothpaste top~ top_hat topic~ " +
        "tornado tortoise tough~ tour~ tourist~ tournament~ towards~ toy~ trachea tracking~ tracking_number~ trade~ trading~ traditional~ traffic~ trail~ " +
        "trainer~ tram trampoline transfer~ translate~ transport~ transportation~ trap trapezium travel~ tray treat~ treatment~ trekking~ trend~ trendy~ " +
        "triceratops trick~ trim~ trip~ tripod~ troll trolley trombone trophy tropical~ trouble~ trousers trout trowel truck truck_driver~ truth~ tug_of_war~ " +
        "tulip tuna tundra~ turkey turn~ turnip tuxedo tv~ twelve~ twenty~ twig twilight~ twins~ two~ type~ typhoon~ tyre ugly~ unbutton~ underwear undress~ " +
        "uniform~ union~ unique~ universal~ universe~ university~ unlock~ unpack~ untie~ unusual~ up~ update~ upload~ upset~ uranus urban~ use~ useful~ user~ " +
        "username~ vaccination~ vaccine vacuum valentine value~ vampire van variety~ varnish vase vast~ vegetable~ vegetables~ vehicle~ ventilator venus verb~ " +
        "vest veterinarian~ victim~ victory~ video~ video_game vietnamese~ view~ villa~ village~ vine vinegar vineyard~ violence~ violent~ violet violinist~ " +
        "virgo~ virtual~ visa~ vision~ visit~ visitor visual~ vocabulary~ voice~ voicemail~ volume~ vote~ voting~ vulture wafer waffle wage~ wagon waist " +
        "waistcoat wait~ waitress~ wake~ walking walkman wall wallet walnut walrus wand want~ wardrobe warm~ warrior wash wasp waste~ watch waterfall~ " +
        "waterproof~ wavy~ we~ weak~ wealth~ wear~ wearing~ weather~ web~ wedding~ weed week~ weekend~ weekly~ weight~ weird~ well~ western~ wet~ wetland~ " +
        "what~ wheelbarrow wheelchair when~ where~ which~ whisk whiskers whisper whistle~ white whiteboard who~ why~ wife wifi wig wiggle~ wild~ wildfire~ " +
        "wildlife~ willow~ win~ window windpipe windsurfing~ wing wink~ winner wipe~ wire wireless~ wise~ wish~ with~ withdraw~ witness~ wolf woman women~ " +
        "wonderful~ wood woods~ word~ work~ worker~ worksheet~ workshop~ world~ worldwide~ worm worried~ worry~ worst~ wrap wrench wrestle~ wrestling~ " +
        "wrinkled~ wrist writer writing~ written~ wrong~ x_ray_2~ xylophone yacht~ yard~ yarn yawn year~ yell~ yellow~ yesterday~ yorkshire_pudding you~ " +
        "you_re_welcome~ young younger~ your~ youth~ yucky~ zip zombie zone~ zoo~"

    private const val S =
        "adolescent=teenager aim=shooting alone=human approach=towards approved=result astonished=shocked attempt=cliff backache=sore banknote=dollar " +
        "barley=hay beach=holiday beans=bean biscuit=cracker blackberry=raspberry blanket=quilt blush=content boa=snake bog=wetland bookstore=bookshop " +
        "boss=chief boxes=supply bravery=courage bridegroom=groom broken=break broken_leg=injured brook=waterfall bruise=injury building=company " +
        "burger=hamburger cage=prison camping=outdoors carpet=rug challenge=summit chart=average chest_of_drawers=drawer chicken=rooster chimpanzee=chimp " +
        "chips=fries choice=if circle=round climber=cliff climbing=cliff closet=wardrobe cobra=snake college=university compasses=compass conversation=chat " +
        "cooker=stove cornet=cone cot=crib cottage=yard crash=accident crazy=silly creek=waterfall crowded=population cupboard=cabinet curtains=curtain " +
        "cycling=riding cyclist=riding cyclone=typhoon daisy=marigold darts=center dear=valentine definition=literally detective=mystery devil=evil " +
        "diamond=jewel diaper=nappy dice=random disgust=awful dish=curry divided=divide earphones=headphones earthworm=worm east=eastern eating=eat " +
        "elderly=senior end=conclusion everybody=everyone explorer=guide explosion=impact eyeball=eyelid false=wrong forgot=forget frame=picture free=peaceful " +
        "friendly=see_you friends=we fruit=variety furious=anger galaxy=cosmos gasoline=fuel gecko=iguana gem=jewel ghost=spirit glove=gloves " +
        "growth=development guy=man hairbrush=brush half=fraction handcuffs=crime handshake=agreement harbor=navy harbour=navy her=woman him=man home=live " +
        "hospital=clinic hunger=hungry ice_lolly=popsicle idea=bright individual=human industry=pollution ironing=iron itch=itchy jealousy=jealous jigsaw=piece " +
        "jug=volume jumper=cardigan justice=law kid=child labour=labor land=canyon lavender=violet leaflet=page length=range lips=lip load=unpack lung=lungs " +
        "lying=lie magnifier=magnifying_glass magpie=crow maize=corn many=all mare=stallion marsh=wetland maths=math mean=evil meditate=calm melody=music " +
        "mental=brain mist=fog mittens=mitten movement=motion mule=donkey muscle=strength mustache=fake nap=snore necktie=tie newspaper=article nice=pleased " +
        "ninja=warrior noodle_soup=noodle north=northern notepad=note oar=rowing operation=surgery oven=stove pain=headache palace=kingdom palm=raised " +
        "paper=document paper_clip=paperclip pass=result peanuts=nut pearl=clam peek=hide person=human petrol=fuel physical=gymnastics pills=pill " +
        "pleasure=lovely porridge=oats pullover=cardigan purchase=checkout pyjamas=pajamas python=snake raft=rowing rainfall=drizzle raven=crow raw=meat " +
        "refrigerator=fridge region=county relax=lazy remote_control=remote republic=government rib=skeleton rice_bowl=rice river=canyon road=street " +
        "robber=thief roots=root rope=complicated rubbish=waste running=runner runway=departure scream=fear secret=private section=portion serviette=napkin " +
        "shore=coast sign=stop silverware=cutlery singing=sing skiing=slope slippers=slipper smartphone=mobile sneaker=sneakers snooker=billiards sob=suffering " +
        "sock=pair solid=wall somebody=stranger someone=stranger south=southern spaceship=spacecraft spanner=wrench standing=human stare=look stay=live " +
        "stick=twig still=calm storm=thunderstorm stroller=pram struggle=effort stupid=silly sunlight=sunshine superhero=brave surfer=surfing surgeon=surgery " +
        "sweater=cardigan swim=swimming_pool swimmer=swimming_pool tap=faucet teapot=tea tears=suffering terrified=fear thank=grateful theater=theatre " +
        "thermometer=degree thirst=thirsty thumb=good tire=tyre too=also tool=fix town=city trainers=sneakers training=trainer transparent=clear true=confirm " +
        "trunk=bark turning=turn understand=know unhappy=frown unknown=stranger usually=appointment vacuum_cleaner=vacuum valley=canyon viper=snake virus=cell " +
        "wanting=want war=attack warehouse=storage washing=wash way=highway website=browser weeds=weed welfare=support west=western wharf=navy wheat=hay " +
        "wind=breathe winning=champion wool=cotton x_ray=x_ray_2 yoga=calm yummy=delicious"
}
