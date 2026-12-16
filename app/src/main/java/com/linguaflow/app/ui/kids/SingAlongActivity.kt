package com.linguaflow.app.ui.kids

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.linguaflow.app.R
import com.linguaflow.app.core.audio.GlassSoundSynth
import com.linguaflow.app.core.audio.KaraokeStudioRecorder
import com.linguaflow.app.core.audio.KidsSingEngine
import com.linguaflow.app.core.audio.NativeSpeechEngine
import com.linguaflow.app.core.audio.PitchLockedVocalVocoder
import com.linguaflow.app.core.audio.SongAudioManager
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.common.StorybookDialog
import com.linguaflow.app.ui.theme.GlassThemeEngine
import com.linguaflow.app.ui.theme.GlassTouchHelper
import com.linguaflow.app.ui.visual.*

class SingAlongActivity : AppCompatActivity() {

    private enum class PlayMode { IDLE, VOCAL, BEAT, KID_SINGING, KID_REPLAY }

    private data class PhraseSpec(
        val text: String,
        val syllables: List<PitchLockedVocalVocoder.SyllableNote>,
        val chord: IntArray
    )

    private data class LyricBar(
        val fullLineEn: String,
        val fullLineVi: String,
        val phrases: List<PhraseSpec>
    )

    private data class RhymeSong(
        val id: String,
        val shortTitle: String,
        val titleEn: String,
        val titleVi: String,
        val artKeys: List<String>,
        val bars: List<LyricBar>
    )

    private fun sn(syl: String, midi: Int, beats: Int = 1, vowel: Char = 'a') =
        PitchLockedVocalVocoder.SyllableNote(syl, midi, beats, vowel)

    private val C_MAJ = intArrayOf(48, 52, 55)
    private val F_MAJ = intArrayOf(53, 57, 60)
    private val G_MAJ = intArrayOf(43, 47, 50)

    private val songs = listOf(
        RhymeSong(
            "twinkle", "Twinkle Star", "Twinkle, Twinkle, Little Star", "Ngôi sao nhỏ lấp lánh",
            listOf("star", "moon", "sky"),
            listOf(
                LyricBar(
                    "Twinkle, twinkle, little star,", "Lấp lánh, lấp lánh ngôi sao nhỏ,",
                    listOf(
                        PhraseSpec("Twinkle, twinkle,", listOf(sn("Twin", 60, 1, 'i'), sn("kle", 60, 1, 'e'), sn("twin", 67, 1, 'i'), sn("kle", 67, 1, 'e')), C_MAJ),
                        PhraseSpec("little star,", listOf(sn("lit", 69, 1, 'i'), sn("tle", 69, 1, 'e'), sn("star", 67, 2, 'a')), F_MAJ)
                    )
                ),
                LyricBar(
                    "How I wonder what you are!", "Tớ tự hỏi bạn là ai thế nhỉ!",
                    listOf(
                        PhraseSpec("How I wonder", listOf(sn("How", 65, 1, 'a'), sn("I", 65, 1, 'i'), sn("won", 64, 1, 'o'), sn("der", 64, 1, 'e')), F_MAJ),
                        PhraseSpec("what you are!", listOf(sn("what", 62, 1, 'a'), sn("you", 62, 1, 'u'), sn("are", 60, 2, 'a')), G_MAJ)
                    )
                ),
                LyricBar(
                    "Up above the world so high,", "Trên cao tít tận bầu trời xanh,",
                    listOf(
                        PhraseSpec("Up above", listOf(sn("Up", 67, 1, 'a'), sn("a", 67, 1, 'a'), sn("bove", 65, 2, 'a')), C_MAJ),
                        PhraseSpec("the world so high,", listOf(sn("the", 65, 1, 'e'), sn("world", 64, 1, 'e'), sn("so", 64, 1, 'o'), sn("high", 62, 2, 'i')), G_MAJ)
                    )
                ),
                LyricBar(
                    "Like a diamond in the sky!", "Như viên kim cương tỏa sáng lung linh!",
                    listOf(
                        PhraseSpec("Like a diamond", listOf(sn("Like", 67, 1, 'i'), sn("a", 67, 1, 'a'), sn("dia", 65, 1, 'i'), sn("mond", 65, 1, 'o')), C_MAJ),
                        PhraseSpec("in the sky!", listOf(sn("in", 64, 1, 'i'), sn("the", 64, 1, 'e'), sn("sky", 60, 2, 'i')), G_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "head_shoulders", "Head & Shoulders", "Head, Shoulders, Knees and Toes", "Đầu, Vai, Đầu gối & Ngón chân",
            listOf("head", "shoulder", "knee"),
            listOf(
                LyricBar(
                    "Head, shoulders, knees and toes!", "Đầu, vai, đầu gối và ngón chân!",
                    listOf(
                        PhraseSpec("Head, shoulders,", listOf(sn("Head", 67, 2, 'e'), sn("shoul", 64, 1, 'o'), sn("ders", 60, 1, 'e')), C_MAJ),
                        PhraseSpec("knees and toes!", listOf(sn("knees", 62, 1, 'i'), sn("and", 64, 1, 'a'), sn("toes", 60, 2, 'o')), G_MAJ)
                    )
                ),
                LyricBar(
                    "Knees and toes! Knees and toes!", "Đầu gối và ngón chân!",
                    listOf(
                        PhraseSpec("Knees and toes!", listOf(sn("Knees", 64, 1, 'i'), sn("and", 65, 1, 'a'), sn("toes", 62, 2, 'o')), G_MAJ),
                        PhraseSpec("Knees and toes!", listOf(sn("Knees", 65, 1, 'i'), sn("and", 67, 1, 'a'), sn("toes", 69, 2, 'o')), C_MAJ)
                    )
                ),
                LyricBar(
                    "And eyes, and ears, and mouth, and nose!", "Và mắt, và tai, và miệng, và mũi!",
                    listOf(
                        PhraseSpec("And eyes, and ears,", listOf(sn("And", 67, 1, 'a'), sn("eyes", 69, 1, 'i'), sn("and", 67, 1, 'a'), sn("ears", 64, 1, 'i')), C_MAJ),
                        PhraseSpec("and mouth, and nose!", listOf(sn("and", 65, 1, 'a'), sn("mouth", 67, 1, 'a'), sn("and", 64, 1, 'a'), sn("nose", 60, 2, 'o')), F_MAJ)
                    )
                ),
                LyricBar(
                    "Head, shoulders, knees and toes!", "Đầu, vai, đầu gối và ngón chân!",
                    listOf(
                        PhraseSpec("Head, shoulders,", listOf(sn("Head", 67, 2, 'e'), sn("shoul", 64, 1, 'o'), sn("ders", 60, 1, 'e')), C_MAJ),
                        PhraseSpec("knees and toes!", listOf(sn("knees", 62, 1, 'i'), sn("and", 64, 1, 'a'), sn("toes", 60, 2, 'o')), G_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "abc", "ABC Song", "The Alphabet Song A–Z", "Bài ca Bảng chữ cái",
            listOf("apple", "book", "crayon"),
            listOf(
                LyricBar(
                    "A B C D E F G", "A B C D E F G",
                    listOf(
                        PhraseSpec("A B C D", listOf(sn("A", 60, 1, 'e'), sn("B", 60, 1, 'i'), sn("C", 67, 1, 'i'), sn("D", 67, 1, 'i')), C_MAJ),
                        PhraseSpec("E F G", listOf(sn("E", 69, 1, 'i'), sn("F", 69, 1, 'e'), sn("G", 67, 2, 'i')), F_MAJ)
                    )
                ),
                LyricBar(
                    "H I J K L M N O P", "H I J K L M N O P",
                    listOf(
                        PhraseSpec("H I J K", listOf(sn("H", 65, 1, 'e'), sn("I", 65, 1, 'i'), sn("J", 64, 1, 'e'), sn("K", 64, 1, 'e')), F_MAJ),
                        PhraseSpec("L M N O P", listOf(sn("L", 62, 1, 'e'), sn("M", 62, 1, 'e'), sn("N", 62, 1, 'e'), sn("O", 62, 1, 'o'), sn("P", 60, 2, 'i')), G_MAJ)
                    )
                ),
                LyricBar(
                    "Q R S T U and V", "Q R S T U và V",
                    listOf(
                        PhraseSpec("Q R S", listOf(sn("Q", 67, 1, 'u'), sn("R", 67, 1, 'a'), sn("S", 65, 2, 'e')), C_MAJ),
                        PhraseSpec("T U and V", listOf(sn("T", 64, 1, 'i'), sn("U", 64, 1, 'u'), sn("and", 62, 1, 'a'), sn("V", 62, 2, 'i')), G_MAJ)
                    )
                ),
                LyricBar(
                    "W X Y and Z! Now I know my ABCs!", "W X Y và Z! Giờ bé thuộc ABC rồi!",
                    listOf(
                        PhraseSpec("W X Y and Z!", listOf(sn("Dou", 67, 1, 'a'), sn("ble", 67, 1, 'e'), sn("U", 65, 1, 'u'), sn("X", 64, 1, 'e'), sn("Y", 62, 1, 'i'), sn("and", 62, 1, 'a'), sn("Z", 60, 2, 'i')), C_MAJ),
                        PhraseSpec("Now I know my ABCs!", listOf(sn("Now", 64, 1, 'a'), sn("I", 65, 1, 'i'), sn("know", 67, 1, 'o'), sn("my", 64, 1, 'i'), sn("A", 62, 1, 'e'), sn("B", 62, 1, 'i'), sn("Cs", 60, 2, 'i')), G_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "macdonald", "Old MacDonald", "Old MacDonald Had a Farm", "Nông trại vui của bác MacDonald",
            listOf("cow", "duck", "pig"),
            listOf(
                LyricBar(
                    "Old MacDonald had a farm, E-I-E-I-O!", "Bác MacDonald có một nông trại vui!",
                    listOf(
                        PhraseSpec("Old MacDonald had a farm,", listOf(sn("Old", 67, 1, 'o'), sn("Mac", 67, 1, 'a'), sn("Don", 67, 1, 'o'), sn("ald", 62, 1, 'a'), sn("had", 64, 1, 'a'), sn("a", 64, 1, 'a'), sn("farm", 62, 2, 'a')), G_MAJ),
                        PhraseSpec("E-I-E-I-O!", listOf(sn("E", 71, 1, 'i'), sn("I", 71, 1, 'i'), sn("E", 69, 1, 'i'), sn("I", 69, 1, 'i'), sn("O", 67, 2, 'o')), C_MAJ)
                    )
                ),
                LyricBar(
                    "And on his farm he had a cow, E-I-E-I-O!", "Trên nông trại có một chú bò sữa,",
                    listOf(
                        PhraseSpec("And on his farm he had a cow,", listOf(sn("And", 62, 1, 'a'), sn("on", 67, 1, 'o'), sn("his", 67, 1, 'i'), sn("farm", 67, 1, 'a'), sn("he", 62, 1, 'i'), sn("had", 64, 1, 'a'), sn("a", 64, 1, 'a'), sn("cow", 62, 2, 'a')), G_MAJ),
                        PhraseSpec("E-I-E-I-O!", listOf(sn("E", 71, 1, 'i'), sn("I", 71, 1, 'i'), sn("E", 69, 1, 'i'), sn("I", 69, 1, 'i'), sn("O", 67, 2, 'o')), C_MAJ)
                    )
                ),
                LyricBar(
                    "With a moo-moo here and a moo-moo there!", "Kêu ò ó bên này, ùm bò bên kia!",
                    listOf(
                        PhraseSpec("With a moo-moo here", listOf(sn("With", 62, 1, 'i'), sn("a", 62, 1, 'a'), sn("moo", 67, 1, 'u'), sn("moo", 67, 1, 'u'), sn("here", 67, 2, 'i')), G_MAJ),
                        PhraseSpec("and a moo-moo there!", listOf(sn("and", 62, 1, 'a'), sn("a", 62, 1, 'a'), sn("moo", 67, 1, 'u'), sn("moo", 67, 1, 'u'), sn("there", 67, 2, 'e')), G_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "rain", "Rain Go Away", "Rain, Rain, Go Away", "Mưa ơi mưa tạnh đi nhé",
            listOf("rain", "sun", "playground"),
            listOf(
                LyricBar(
                    "Rain, rain, go away,", "Mưa ơi, mưa ơi hãy tạnh đi,",
                    listOf(
                        PhraseSpec("Rain, rain,", listOf(sn("Rain", 67, 2, 'e'), sn("rain", 64, 2, 'e')), C_MAJ),
                        PhraseSpec("go away,", listOf(sn("go", 67, 1, 'o'), sn("a", 67, 1, 'a'), sn("way", 64, 2, 'e')), C_MAJ)
                    )
                ),
                LyricBar(
                    "Come again another day!", "Hôm khác mưa hãy quay lại nhé!",
                    listOf(
                        PhraseSpec("Come again", listOf(sn("Come", 67, 1, 'a'), sn("a", 67, 1, 'a'), sn("gain", 64, 2, 'e')), F_MAJ),
                        PhraseSpec("another day!", listOf(sn("a", 69, 1, 'a'), sn("no", 67, 1, 'a'), sn("ther", 67, 1, 'e'), sn("day", 64, 2, 'e')), G_MAJ)
                    )
                ),
                LyricBar(
                    "Little children want to play,", "Các bạn nhỏ đang muốn ra sân chơi,",
                    listOf(
                        PhraseSpec("Little children", listOf(sn("Lit", 67, 1, 'i'), sn("tle", 67, 1, 'e'), sn("chil", 64, 1, 'i'), sn("dren", 64, 1, 'e')), C_MAJ),
                        PhraseSpec("want to play,", listOf(sn("want", 69, 1, 'o'), sn("to", 67, 1, 'u'), sn("play", 64, 2, 'e')), F_MAJ)
                    )
                ),
                LyricBar(
                    "Rain, rain, go away!", "Mưa ơi mau tạnh cho nắng lên!",
                    listOf(
                        PhraseSpec("Rain, rain,", listOf(sn("Rain", 67, 2, 'e'), sn("rain", 64, 2, 'e')), C_MAJ),
                        PhraseSpec("go away!", listOf(sn("go", 67, 1, 'o'), sn("a", 64, 1, 'a'), sn("way", 60, 2, 'e')), G_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "ducks", "Five Little Ducks", "Five Little Ducks", "Năm chú vịt con",
            listOf("duck", "lake", "sun"),
            listOf(
                LyricBar(
                    "Five little ducks went out one day,", "Năm chú vịt con đi dạo một ngày,",
                    listOf(
                        PhraseSpec("Five little ducks", listOf(sn("Five", 60, 1, 'i'), sn("lit", 64, 1, 'i'), sn("tle", 67, 1, 'e'), sn("ducks", 67, 1, 'a')), C_MAJ),
                        PhraseSpec("went out one day,", listOf(sn("went", 69, 1, 'e'), sn("out", 69, 1, 'a'), sn("one", 67, 1, 'a'), sn("day", 67, 2, 'e')), F_MAJ)
                    )
                ),
                LyricBar(
                    "Over the hill and far away!", "Vượt qua ngọn đồi ra tận đằng xa!",
                    listOf(
                        PhraseSpec("Over the hill", listOf(sn("O", 65, 1, 'o'), sn("ver", 65, 1, 'e'), sn("the", 64, 1, 'e'), sn("hill", 64, 1, 'i')), F_MAJ),
                        PhraseSpec("and far away!", listOf(sn("and", 62, 1, 'a'), sn("far", 62, 1, 'a'), sn("a", 60, 1, 'a'), sn("way", 60, 2, 'e')), G_MAJ)
                    )
                ),
                LyricBar(
                    "Mother duck said: Quack, quack, quack!", "Vịt mẹ gọi to: Cạp, cạp, cạp!",
                    listOf(
                        PhraseSpec("Mother duck said:", listOf(sn("Mo", 67, 1, 'a'), sn("ther", 67, 1, 'e'), sn("duck", 65, 1, 'a'), sn("said", 64, 1, 'e')), C_MAJ),
                        PhraseSpec("Quack, quack, quack!", listOf(sn("Quack", 69, 1, 'a'), sn("quack", 69, 1, 'a'), sn("quack", 67, 2, 'a')), G_MAJ)
                    )
                ),
                LyricBar(
                    "And all five ducks came swimming back!", "Thế là cả năm chú vịt bơi về!",
                    listOf(
                        PhraseSpec("And all five ducks", listOf(sn("And", 60, 1, 'a'), sn("all", 64, 1, 'o'), sn("five", 67, 1, 'i'), sn("ducks", 69, 1, 'a')), C_MAJ),
                        PhraseSpec("came swimming back!", listOf(sn("came", 67, 1, 'e'), sn("swim", 65, 1, 'i'), sn("ming", 64, 1, 'i'), sn("back", 60, 2, 'a')), G_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "happy", "If You're Happy", "If You're Happy and You Know It", "Nếu bạn vui hãy vỗ tay",
            listOf("happy", "clap", "jump"),
            listOf(
                LyricBar(
                    "If you're happy and you know it, clap your hands!", "Nếu bạn thấy vui hãy vỗ đôi bàn tay!",
                    listOf(
                        PhraseSpec("If you're happy and you know it,", listOf(sn("If", 60, 1, 'i'), sn("you're", 60, 1, 'u'), sn("hap", 65, 1, 'a'), sn("py", 65, 1, 'i'), sn("and", 65, 1, 'a'), sn("you", 65, 1, 'u'), sn("know", 65, 1, 'o'), sn("it", 65, 1, 'i')), F_MAJ),
                        PhraseSpec("clap your hands!", listOf(sn("clap", 64, 1, 'a'), sn("your", 65, 1, 'o'), sn("hands", 67, 2, 'a')), C_MAJ)
                    )
                ),
                LyricBar(
                    "If you're happy and you know it, smile so bright!", "Nếu bạn thấy vui hãy cười thật tươi!",
                    listOf(
                        PhraseSpec("If you're happy and you know it,", listOf(sn("If", 60, 1, 'i'), sn("you're", 60, 1, 'u'), sn("hap", 67, 1, 'a'), sn("py", 67, 1, 'i'), sn("and", 67, 1, 'a'), sn("you", 67, 1, 'u'), sn("know", 67, 1, 'o'), sn("it", 67, 1, 'i')), C_MAJ),
                        PhraseSpec("smile so bright!", listOf(sn("smile", 65, 1, 'i'), sn("so", 67, 1, 'o'), sn("bright", 69, 2, 'i')), F_MAJ)
                    )
                ),
                LyricBar(
                    "If you're happy and you know it, jump up high!", "Nếu bạn thấy vui hãy nhảy thật cao!",
                    listOf(
                        PhraseSpec("If you're happy and you know it,", listOf(sn("If", 69, 1, 'i'), sn("you're", 69, 1, 'u'), sn("hap", 70, 1, 'a'), sn("py", 70, 1, 'i'), sn("and", 70, 1, 'a'), sn("you", 70, 1, 'u'), sn("know", 65, 1, 'o'), sn("it", 65, 1, 'i')), F_MAJ),
                        PhraseSpec("jump up high!", listOf(sn("jump", 69, 1, 'a'), sn("up", 67, 1, 'a'), sn("high", 65, 2, 'i')), C_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "bus", "Wheels on the Bus", "The Wheels on the Bus", "Bánh xe buýt quay tròn",
            listOf("bus", "driver", "town"),
            listOf(
                LyricBar(
                    "The wheels on the bus go round and round,", "Bánh xe buýt quay tròn quay tròn,",
                    listOf(
                        PhraseSpec("The wheels on the bus", listOf(sn("The", 60, 1, 'e'), sn("wheels", 65, 1, 'i'), sn("on", 65, 1, 'o'), sn("the", 65, 1, 'e'), sn("bus", 65, 1, 'a')), F_MAJ),
                        PhraseSpec("go round and round,", listOf(sn("go", 69, 1, 'o'), sn("round", 72, 1, 'a'), sn("and", 69, 1, 'a'), sn("round", 65, 2, 'a')), C_MAJ)
                    )
                ),
                LyricBar(
                    "Round and round, round and round!", "Quay tròn đều trên phố xinh!",
                    listOf(
                        PhraseSpec("Round and round,", listOf(sn("Round", 67, 1, 'a'), sn("and", 64, 1, 'a'), sn("round", 60, 2, 'a')), C_MAJ),
                        PhraseSpec("round and round!", listOf(sn("round", 72, 1, 'a'), sn("and", 69, 1, 'a'), sn("round", 65, 2, 'a')), F_MAJ)
                    )
                ),
                LyricBar(
                    "The horn on the bus goes beep, beep, beep!", "Còi xe buýt kêu bíp, bíp, bíp!",
                    listOf(
                        PhraseSpec("The horn on the bus", listOf(sn("The", 60, 1, 'e'), sn("horn", 65, 1, 'o'), sn("on", 65, 1, 'o'), sn("the", 65, 1, 'e'), sn("bus", 65, 1, 'a')), F_MAJ),
                        PhraseSpec("goes beep, beep, beep!", listOf(sn("goes", 69, 1, 'o'), sn("beep", 72, 1, 'i'), sn("beep", 69, 1, 'i'), sn("beep", 65, 2, 'i')), C_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "sheep", "Black Sheep", "Baa, Baa, Black Sheep", "Chú cừu đen dễ thương",
            listOf("sheep", "bag", "boy"),
            listOf(
                LyricBar(
                    "Baa, baa, black sheep, have you any wool?", "Be be cừu đen ơi, bạn có len không?",
                    listOf(
                        PhraseSpec("Baa, baa, black sheep,", listOf(sn("Baa", 60, 1, 'a'), sn("baa", 60, 1, 'a'), sn("black", 67, 1, 'a'), sn("sheep", 67, 1, 'i')), C_MAJ),
                        PhraseSpec("have you any wool?", listOf(sn("have", 69, 1, 'a'), sn("you", 71, 1, 'u'), sn("a", 72, 1, 'e'), sn("ny", 69, 1, 'i'), sn("wool", 67, 2, 'u')), F_MAJ)
                    )
                ),
                LyricBar(
                    "Yes sir, yes sir, three bags full!", "Dạ có ạ, ba túi đầy ắp luôn!",
                    listOf(
                        PhraseSpec("Yes sir, yes sir,", listOf(sn("Yes", 65, 1, 'e'), sn("sir", 65, 1, 'e'), sn("yes", 64, 1, 'e'), sn("sir", 64, 1, 'e')), F_MAJ),
                        PhraseSpec("three bags full!", listOf(sn("three", 62, 1, 'i'), sn("bags", 62, 1, 'a'), sn("full", 60, 2, 'u')), G_MAJ)
                    )
                ),
                LyricBar(
                    "One for the master, one for the dame,", "Một túi cho ông chủ, một túi cho bà,",
                    listOf(
                        PhraseSpec("One for the master,", listOf(sn("One", 67, 1, 'a'), sn("for", 67, 1, 'o'), sn("the", 65, 1, 'e'), sn("mas", 65, 1, 'a'), sn("ter", 65, 1, 'e')), C_MAJ),
                        PhraseSpec("one for the dame,", listOf(sn("one", 64, 1, 'a'), sn("for", 64, 1, 'o'), sn("the", 62, 1, 'e'), sn("dame", 62, 2, 'e')), G_MAJ)
                    )
                )
            )
        ),
        RhymeSong(
            "boat", "Row Your Boat", "Row, Row, Row Your Boat", "Chèo thuyền nhẹ trên sông",
            listOf("boat", "lake", "dream"),
            listOf(
                LyricBar(
                    "Row, row, row your boat,", "Chèo, chèo, chèo chiếc thuyền xinh,",
                    listOf(
                        PhraseSpec("Row, row,", listOf(sn("Row", 60, 2, 'o'), sn("row", 60, 2, 'o')), C_MAJ),
                        PhraseSpec("row your boat,", listOf(sn("row", 60, 1, 'o'), sn("your", 62, 1, 'o'), sn("boat", 64, 2, 'o')), C_MAJ)
                    )
                ),
                LyricBar(
                    "Gently down the stream!", "Nhẹ nhàng xuôi theo dòng suối mát!",
                    listOf(
                        PhraseSpec("Gently down", listOf(sn("Gent", 64, 1, 'e'), sn("ly", 62, 1, 'i'), sn("down", 64, 2, 'a')), C_MAJ),
                        PhraseSpec("the stream!", listOf(sn("the", 65, 1, 'e'), sn("stream", 67, 3, 'i')), G_MAJ)
                    )
                ),
                LyricBar(
                    "Merrily, merrily, merrily, merrily,", "Vui vẻ, hân hoan, rộn tiếng cười,",
                    listOf(
                        PhraseSpec("Merrily, merrily,", listOf(sn("Mer", 72, 1, 'e'), sn("ri", 72, 1, 'i'), sn("ly", 72, 1, 'i'), sn("mer", 67, 1, 'e'), sn("ri", 67, 1, 'i'), sn("ly", 67, 1, 'i')), C_MAJ),
                        PhraseSpec("merrily, merrily,", listOf(sn("mer", 64, 1, 'e'), sn("ri", 64, 1, 'i'), sn("ly", 64, 1, 'i'), sn("mer", 60, 1, 'e'), sn("ri", 60, 1, 'i'), sn("ly", 60, 1, 'i')), C_MAJ)
                    )
                ),
                LyricBar(
                    "Life is but a dream!", "Cuộc sống đẹp như một giấc mơ!",
                    listOf(
                        PhraseSpec("Life is but", listOf(sn("Life", 67, 1, 'i'), sn("is", 65, 1, 'i'), sn("but", 64, 2, 'a')), G_MAJ),
                        PhraseSpec("a dream!", listOf(sn("a", 62, 1, 'a'), sn("dream", 60, 3, 'i')), C_MAJ)
                    )
                )
            )
        )
    )

    private lateinit var singEngine: KidsSingEngine
    private lateinit var wordSpeech: NativeSpeechEngine
    private lateinit var rootLayout: LinearLayout
    private lateinit var container: LinearLayout
    private var skyBackdrop: ScenicBackdropView? = null

    private var songIdx = 0
    private var playMode = PlayMode.IDLE
    private var slowMode = false
    private var progressPct = 0
    private var statusBanner: String = ""
    private var customLrcLines: List<SongAudioManager.LrcLine> = emptyList()
    private var pendingImportKind: SongAudioManager.TrackKind? = null
    private var pendingImportLrc: Boolean = false
    private var lastPodiumBeat = -1

    private var tvLyricEn: TextView? = null
    private var tvLyricVi: TextView? = null
    private var starProgressView: SmilingStarProgressView? = null
    private var tvScoreStatus: TextView? = null
    private var soundwaveView: SoundwaveVisualizerView? = null
    private var mascotView: RobotMascotView? = null
    private var confettiView: ConfettiOverlayView? = null
    private val podiumCards = mutableListOf<View>()

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    private val audioFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val song = songs[songIdx % songs.size]
        if (pendingImportLrc) {
            pendingImportLrc = false
            val (ok, msg) = SongAudioManager.importLrcFromUri(this, song.id, uri)
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            if (ok) {
                customLrcLines = SongAudioManager.loadCustomLrc(this, song.id)
                GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE)
                postRender()
            }
            return@registerForActivityResult
        }
        val kind = pendingImportKind ?: return@registerForActivityResult
        pendingImportKind = null
        val (ok, msg) = SongAudioManager.importTrackFromUri(this, song.id, kind, uri)
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        if (ok) {
            GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
            statusBanner = "✅ $msg"
            postRender()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProfileManager.init(this)
        singEngine = KidsSingEngine(this)
        wordSpeech = NativeSpeechEngine(this)

        setContentView(R.layout.activity_scroll_shell)
        skyBackdrop = findViewById(R.id.shell_scenic_bg)
        rootLayout = findViewById(R.id.shell_root)
        container = findViewById(R.id.shell_container)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).apply {
            GlassTouchHelper.attachSpring(this)
        }.setOnClickListener {
            stopAllAudio()
            finish()
        }

        customLrcLines = SongAudioManager.loadCustomLrc(this, songs[songIdx].id)
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 406 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Đã bật Micro! Bắt đầu thu giọng bé hát cùng nhạc nền nhé!", Toast.LENGTH_SHORT).show()
            startKidSingingWithBeat()
        }
    }

    override fun onPause() {
        super.onPause()
        stopAllAudio()
        wordSpeech.stopSpeaking()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAllAudio()
        singEngine.release()
        wordSpeech.release()
    }

    private fun stopAllAudio() {
        val wasKidSinging = (playMode == PlayMode.KID_SINGING)
        playMode = PlayMode.IDLE
        SongAudioManager.stop()
        singEngine.stop()
        if (wasKidSinging) {
            KaraokeStudioRecorder.stopRecording()
        } else {
            KaraokeStudioRecorder.stopAll()
        }
        soundwaveView?.setPlaying(false)
        soundwaveView?.setLiveMicLevel(0f)
        mascotView?.setMood(RobotMascotView.Mood.HAPPY)
    }

    private fun postRender() {
        container.post { if (!isFinishing && !isDestroyed) render() }
    }

    private fun buildPhrasesForSong(song: RhymeSong): List<KidsSingEngine.SingPhrase> {
        val out = mutableListOf<KidsSingEngine.SingPhrase>()
        for (bar in song.bars) {
            var searchFrom = 0
            for (ps in bar.phrases) {
                val foundIdx = bar.fullLineEn.indexOf(ps.text, startIndex = searchFrom)
                val offset = if (foundIdx >= 0) foundIdx else searchFrom
                searchFrom = offset + ps.text.length
                out.add(
                    KidsSingEngine.SingPhrase(
                        textEn = ps.text,
                        fullLineEn = bar.fullLineEn,
                        fullLineVi = bar.fullLineVi,
                        charOffsetInLine = offset,
                        syllableNotes = ps.syllables,
                        chordMidi = ps.chord
                    )
                )
            }
        }
        return out
    }

    private fun startTrackMode(mode: PlayMode) {
        stopAllAudio()
        wordSpeech.stopSpeaking()
        val song = songs[songIdx % songs.size]
        customLrcLines = SongAudioManager.loadCustomLrc(this, song.id)
        playMode = mode
        progressPct = 3
        lastPodiumBeat = -1
        val beatOnly = (mode == PlayMode.BEAT)
        val kind = if (beatOnly) SongAudioManager.TrackKind.BEAT else SongAudioManager.TrackKind.VOCAL

        render()
        soundwaveView?.setPlaying(true)
        mascotView?.setMood(if (beatOnly) RobotMascotView.Mood.LISTENING else RobotMascotView.Mood.SINGING)

        val startedReal = SongAudioManager.playRealTrack(
            context = this,
            songId = song.id,
            kind = kind,
            slowMode = slowMode,
            volume = 1.0f,
            onProgress = { posMs, durMs ->
                if (!isFinishing && !isDestroyed && playMode == mode) {
                    updateKaraokeFromMediaPosition(song, posMs, durMs)
                }
            },
            onComplete = {
                if (!isFinishing && !isDestroyed && playMode == mode) {
                    onSongCompleted(rewardStars = 3, msg = "🎶 Bé hát hay quá! (+3 ⭐)")
                }
            }
        )
        if (startedReal) {
            tvScoreStatus?.text = if (beatOnly) "🎹 Đang phát Nhạc nền Beat MP3/OGG thật!" else "🎵 Đang phát Ca sĩ hát MP3/OGG thật!"
            return
        }

        val songPhrases = buildPhrasesForSong(song)
        tvScoreStatus?.text = if (beatOnly) {
            "🎹 Đang phát Nhạc nền Beat sẵn có (Bố mẹ có thể nạp thêm MP3!)"
        } else {
            "🎤 Đang hát sẵn có · Bấm '📂 Nạp MP3' góc trên để ghép ca sĩ thật!"
        }
        singEngine.startSong(
            songPhrases = songPhrases,
            slow = slowMode,
            beatOnly = beatOnly,
            volumeScale = 1.0f,
            onRange = { lineEn, lineVi, hlStart, hlEnd, pct ->
                if (!isFinishing && !isDestroyed && playMode == mode) {
                    progressPct = pct
                    applyHighlightSpan(lineEn, lineVi, hlStart, hlEnd)
                    starProgressView?.setProgressPct(pct)
                }
            },
            onBeat = { beat -> pulsePodium(beat) },
            onComplete = {
                if (!isFinishing && !isDestroyed && playMode == mode) {
                    onSongCompleted(rewardStars = 3, msg = "🎶 Bé hát hay quá! (+3 ⭐)")
                }
            }
        )
    }

    private fun startKidSingingWithBeat() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 406)
            return
        }
        stopAllAudio()
        wordSpeech.stopSpeaking()
        val song = songs[songIdx % songs.size]
        customLrcLines = SongAudioManager.loadCustomLrc(this, song.id)
        playMode = PlayMode.KID_SINGING
        progressPct = 2
        lastPodiumBeat = -1
        statusBanner = "🔴 Bé hãy hát theo chữ vàng cùng nhạc nền nhé!"
        render()

        soundwaveView?.setPlaying(true)
        mascotView?.setMood(RobotMascotView.Mood.LISTENING)

        KaraokeStudioRecorder.startFullSongRecording(
            context = this,
            songId = song.id,
            onLevel = { lvl ->
                if (!isFinishing && !isDestroyed && playMode == PlayMode.KID_SINGING) {
                    soundwaveView?.setLiveMicLevel(lvl)
                }
            },
            onStopped = { summary ->
                if (isFinishing || isDestroyed) return@startFullSongRecording
                SongAudioManager.stop()
                singEngine.stop()
                playMode = PlayMode.IDLE
                soundwaveView?.setPlaying(false)
                soundwaveView?.setLiveMicLevel(0f)
                if (summary.saved && summary.scorePoints >= 85) {
                    val prof = ProfileManager.getActiveProfile()
                    prof.starsBank += 4; prof.petXp += 20
                    ProfileManager.markDailyQuestStep(1)
                    ProfileManager.recordSkillProgress(speak = 4, listen = 2)
                    ProfileManager.addXp(20)
                    ProfileManager.save()
                    statusBanner = "🏆 Bé hát cực hay (${summary.scorePoints}đ · ${summary.durationSec}s)! +4 ⭐ · Bấm 'Nghe lại bé hát' nhé!"
                    GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
                    confettiView?.burst()
                    mascotView?.bounceCheer()
                } else if (summary.saved) {
                    statusBanner = "🎤 Đã lưu bản thu ${summary.durationSec}s! Lần sau bé hát to hơn cùng Lingua nhé! (+1 ⭐)"
                    val prof = ProfileManager.getActiveProfile()
                    prof.starsBank += 1; ProfileManager.save()
                    GlassSoundSynth.play(GlassSoundSynth.Kind.CORRECT, 1)
                } else {
                    statusBanner = "Chưa thu được giọng bé, bấm '🎙️ Bé tự hát' để thử lại nhé!"
                }
                postRender()
            }
        )

        val status = SongAudioManager.getTrackStatus(this, song.id)
        val startedRealBeat = if (status.hasAnyBeat) {
            SongAudioManager.playRealTrack(
                context = this,
                songId = song.id,
                kind = SongAudioManager.TrackKind.BEAT,
                slowMode = slowMode,
                volume = 0.58f,
                onProgress = { posMs, durMs ->
                    if (!isFinishing && !isDestroyed && playMode == PlayMode.KID_SINGING) {
                        updateKaraokeFromMediaPosition(song, posMs, durMs)
                    }
                },
                onComplete = {
                    if (playMode == PlayMode.KID_SINGING) KaraokeStudioRecorder.stopRecording()
                }
            )
        } else false

        if (!startedRealBeat) {
            val songPhrases = buildPhrasesForSong(song)
            singEngine.startSong(
                songPhrases = songPhrases,
                slow = slowMode,
                beatOnly = true,
                volumeScale = 0.62f,
                onRange = { lineEn, lineVi, hlStart, hlEnd, pct ->
                    if (!isFinishing && !isDestroyed && playMode == PlayMode.KID_SINGING) {
                        progressPct = pct
                        applyHighlightSpan(lineEn, lineVi, hlStart, hlEnd)
                        starProgressView?.setProgressPct(pct)
                    }
                },
                onBeat = { beat -> pulsePodium(beat) },
                onComplete = {
                    if (playMode == PlayMode.KID_SINGING) KaraokeStudioRecorder.stopRecording()
                }
            )
        }
    }

    private fun replayKidSingingWithBeat() {
        val song = songs[songIdx % songs.size]
        if (!KaraokeStudioRecorder.hasSavedTake(this, song.id)) {
            Toast.makeText(this, "Bé bấm '🎙️ Bé tự hát' để thu bài này trước nhé!", Toast.LENGTH_SHORT).show()
            return
        }
        stopAllAudio()
        playMode = PlayMode.KID_REPLAY
        progressPct = 5
        statusBanner = "🔊 Đang phát lại giọng hát của bé hòa cùng nhạc nền!"
        render()
        soundwaveView?.setPlaying(true)
        mascotView?.setMood(RobotMascotView.Mood.STAR_EYES)

        val status = SongAudioManager.getTrackStatus(this, song.id)
        val startedRealBeat = if (status.hasAnyBeat) {
            SongAudioManager.playRealTrack(
                context = this, songId = song.id, kind = SongAudioManager.TrackKind.BEAT,
                slowMode = slowMode, volume = 0.42f,
                onProgress = { posMs, durMs ->
                    if (!isFinishing && !isDestroyed && playMode == PlayMode.KID_REPLAY) {
                        updateKaraokeFromMediaPosition(song, posMs, durMs)
                    }
                },
                onComplete = {}
            )
        } else false

        if (!startedRealBeat) {
            singEngine.startSong(
                songPhrases = buildPhrasesForSong(song), slow = slowMode, beatOnly = true, volumeScale = 0.44f,
                onRange = { lineEn, lineVi, hlStart, hlEnd, pct ->
                    if (!isFinishing && !isDestroyed && playMode == PlayMode.KID_REPLAY) {
                        progressPct = pct
                        applyHighlightSpan(lineEn, lineVi, hlStart, hlEnd)
                        starProgressView?.setProgressPct(pct)
                    }
                },
                onBeat = { beat -> pulsePodium(beat) },
                onComplete = {}
            )
        }

        KaraokeStudioRecorder.playSavedTake(this, song.id) {
            if (!isFinishing && !isDestroyed && playMode == PlayMode.KID_REPLAY) {
                stopAllAudio()
                statusBanner = "🌟 Giọng hát của bé dễ thương quá đi thôi!"
                postRender()
            }
        }
    }

    private fun updateKaraokeFromMediaPosition(song: RhymeSong, posMs: Int, durMs: Int) {
        val safeDur = durMs.coerceAtLeast(1000)
        val pct = ((posMs * 100L) / safeDur).toInt().coerceIn(1, 100)
        progressPct = pct
        starProgressView?.setProgressPct(pct)

        val beatStep = posMs / 460
        if (beatStep != lastPodiumBeat) {
            lastPodiumBeat = beatStep
            pulsePodium(beatStep)
        }

        if (customLrcLines.isNotEmpty()) {
            var activeIdx = 0
            for (i in customLrcLines.indices) {
                if (posMs >= customLrcLines[i].timeMs) activeIdx = i else break
            }
            val line = customLrcLines[activeIdx]
            val nextTime = customLrcLines.getOrNull(activeIdx + 1)?.timeMs ?: safeDur.toLong()
            val spanMs = (nextTime - line.timeMs).coerceAtLeast(300L)
            val frac = ((posMs - line.timeMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
            val hlEnd = (line.text.length * frac).toInt().coerceIn(0, line.text.length)
            applyHighlightSpan(line.text, song.titleVi, 0, hlEnd)
            return
        }

        if (song.bars.isEmpty()) return
        val totalBars = song.bars.size
        val barFloat = (posMs.toFloat() / safeDur.toFloat()) * totalBars
        val barIdx = barFloat.toInt().coerceIn(0, totalBars - 1)
        val inBarFrac = (barFloat - barIdx).coerceIn(0f, 0.999f)
        val bar = song.bars[barIdx]
        val words = bar.fullLineEn.split(" ")
        val wIdx = (inBarFrac * words.size).toInt().coerceIn(0, words.lastIndex)
        var start = 0
        for (i in 0 until wIdx) start += words[i].length + 1
        val end = (start + words[wIdx].length).coerceAtMost(bar.fullLineEn.length)
        applyHighlightSpan(bar.fullLineEn, bar.fullLineVi, start.coerceIn(0, bar.fullLineEn.length), end)
    }

    private fun pulsePodium(beat: Int) {
        if (!isFinishing && !isDestroyed && podiumCards.isNotEmpty()) {
            val targetCard = podiumCards[beat % podiumCards.size]
            val sx = ObjectAnimator.ofFloat(targetCard, "scaleX", 1f, 1.09f, 1f).setDuration(220L)
            val sy = ObjectAnimator.ofFloat(targetCard, "scaleY", 1f, 1.09f, 1f).setDuration(220L)
            AnimatorSet().apply { playTogether(sx, sy); start() }
        }
    }

    private fun onSongCompleted(rewardStars: Int, msg: String) {
        playMode = PlayMode.IDLE
        progressPct = 100
        soundwaveView?.setPlaying(false)
        val p = ProfileManager.getActiveProfile()
        p.starsBank += rewardStars
        p.petXp += 15
        ProfileManager.markDailyQuestStep(1)
        ProfileManager.recordSkillProgress(listen = 3, speak = 2)
        ProfileManager.addXp(15)
        ProfileManager.save()
        statusBanner = msg
        GlassSoundSynth.play(GlassSoundSynth.Kind.FANFARE)
        confettiView?.burst()
        mascotView?.bounceCheer()
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        postRender()
    }

    private fun applyHighlightSpan(enLine: String, viLine: String, hlStart: Int, hlEnd: Int) {
        val tvEn = tvLyricEn ?: return
        val span = SpannableString(enLine)
        val s = hlStart.coerceIn(0, enLine.length)
        val e = hlEnd.coerceIn(s, enLine.length)
        if (playMode != PlayMode.IDLE && e > s) {
            span.setSpan(BackgroundColorSpan(Color.parseColor("#FDE047")), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            span.setSpan(ForegroundColorSpan(Color.parseColor("#1E293B")), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        tvEn.text = span
        tvLyricVi?.text = viLine
    }

    private fun showParentMp3ManagerDialog() {
        stopAllAudio()
        val palette = GlassThemeEngine.buildPalette(this)
        val song = songs[songIdx % songs.size]
        val st = SongAudioManager.getTrackStatus(this, song.id)

        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(TextView(this).apply {
            text = "Bài đang chọn: ${song.titleEn}\n\nBố mẹ tải sẵn bài hát MP3/OGG trên mạng về máy rồi nạp vào 2 ô dưới. App lưu ngoại tuyến 100% và tự khớp chữ Karaoke!"
            textSize = 13f; setTextColor(palette.textSecondary); setPadding(0, 0, 0, dp(10))
        })

        fun addTrackRow(title: String, loaded: Boolean, fileName: String, kind: SongAudioManager.TrackKind) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GlassThemeEngine.candyCard(if (kind == SongAudioManager.TrackKind.VOCAL) 0 else 1, palette, density, 16f)
                setPadding(dp(12), dp(10), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            box.addView(TextView(this).apply {
                text = title; textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(palette.textPrimary)
            })
            box.addView(TextView(this).apply {
                text = if (loaded) "✅ Đã nạp: ${fileName.ifBlank { "File MP3/OGG tùy chỉnh" }}" else "Chưa nạp file (đang dùng nhạc sẵn có của app)"
                textSize = 12f; setTextColor(if (loaded) Color.parseColor("#047857") else palette.textSecondary)
                setPadding(0, dp(2), 0, dp(8))
            })
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(TextView(this).apply {
                text = "📂 Chọn MP3/OGG"; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.accentButton(palette, density, 12f)
                setPadding(dp(10), dp(8), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    pendingImportLrc = false
                    pendingImportKind = kind
                    audioFilePicker.launch(arrayOf("audio/*", "application/ogg", "*/*"))
                }
            })
            if (loaded) {
                row.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(6), 1) })
                row.addView(TextView(this).apply {
                    text = "🗑️ Xóa"; textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                    background = GlassThemeEngine.warmButton(density, 12f)
                    setPadding(dp(10), dp(8), dp(10), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
                    GlassTouchHelper.attachSpring(this)
                    setOnClickListener {
                        SongAudioManager.deleteCustomTrack(this@SingAlongActivity, song.id, kind)
                        Toast.makeText(this@SingAlongActivity, "Đã xóa file tùy chỉnh, quay về nhạc sẵn có.", Toast.LENGTH_SHORT).show()
                        postRender()
                    }
                })
            }
            box.addView(row)
            content.addView(box)
        }

        addTrackRow("1. File Ca sĩ hát (Vocal MP3/OGG)", st.hasCustomVocal, st.vocalName, SongAudioManager.TrackKind.VOCAL)
        addTrackRow("2. File Nhạc nền Beat không lời (MP3/OGG)", st.hasCustomBeat, st.beatName, SongAudioManager.TrackKind.BEAT)

        content.addView(TextView(this).apply {
            text = if (st.hasCustomLrc) "✅ Đã nạp file lời chuẩn .LRC (Chạm để đổi)" else "📂 Nạp file lời chuẩn mốc thời gian .LRC (Tùy chọn)"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(palette.textPrimary)
            background = GlassThemeEngine.glassCard(palette, density, 14f)
            setPadding(dp(10), dp(9), dp(10), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                pendingImportKind = null
                pendingImportLrc = true
                audioFilePicker.launch(arrayOf("text/*", "*/*"))
            }
        })

        StorybookDialog.showCustom(
            context = this,
            title = "📂 Nạp Nhạc MP3/OGG Cho Bé",
            iconName = "sing",
            badgeColorHex = "#8B5CF6",
            contentView = content,
            primaryLabel = "Xong",
            secondaryLabel = null,
            onPrimary = { postRender() }
        )
    }

    private fun render() {
        val palette = GlassThemeEngine.buildPalette(this)
        val p = ProfileManager.getActiveProfile()
        val song = songs[songIdx % songs.size]
        val trackStatus = SongAudioManager.getTrackStatus(this, song.id)
        val hasKidTake = KaraokeStudioRecorder.hasSavedTake(this, song.id)
        val isActive = playMode != PlayMode.IDLE

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !palette.isDark
            isAppearanceLightNavigationBars = !palette.isDark
        }
        skyBackdrop?.setScenic("bg_home_sky", cornerRadiusDp = 0f, isDark = palette.isDark)
        rootLayout.setBackgroundColor(Color.TRANSPARENT)

        val topBar = findViewById<LinearLayout>(R.id.shell_top_bar)
        topBar.background = GlassThemeEngine.glassCard(palette, density, 18f)
        findViewById<KidsUiIconView>(R.id.shell_btn_back).setIcon("back", Color.parseColor("#3B82F6"), Color.WHITE, true)
        findViewById<TextView>(R.id.shell_title).apply { text = "♪ Hát & Vè"; setTextColor(palette.textPrimary) }

        topBar.findViewWithTag<View>("sing_mp3_btn")?.let { topBar.removeView(it) }
        topBar.findViewWithTag<View>("sing_star_pill")?.let { topBar.removeView(it) }

        topBar.addView(TextView(this).apply {
            tag = "sing_mp3_btn"
            text = "📂 Nạp MP3"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = GlassThemeEngine.pinkButton(density, 14f)
            setPadding(dp(10), dp(6), dp(10), dp(9))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener {
                GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                showParentMp3ManagerDialog()
            }
        })
        topBar.addView(TextView(this).apply {
            tag = "sing_star_pill"
            text = "⭐ ${p.starsBank}"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#92400E"))
            background = GlassThemeEngine.candyCard(2, palette, density, 14f)
            setPadding(dp(9), dp(5), dp(9), dp(8))
        })

        container.removeAllViews()
        podiumCards.clear()

        val hScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val pillRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        songs.forEachIndexed { idx, s ->
            val sel = idx == songIdx
            val st = SongAudioManager.getTrackStatus(this, s.id)
            val mp3Badge = if (st.hasAnyVocal || st.hasAnyBeat) "🎵 " else ""
            pillRow.addView(TextView(this).apply {
                text = if (sel) "⭐ $mp3Badge${s.shortTitle}" else "$mp3Badge${s.shortTitle}"
                textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else palette.textPrimary)
                background = GlassThemeEngine.chipBg(palette, sel, density)
                setPadding(dp(14), dp(8), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    stopAllAudio()
                    GlassSoundSynth.play(GlassSoundSynth.Kind.TICK)
                    songIdx = idx
                    progressPct = 0
                    statusBanner = ""
                    customLrcLines = SongAudioManager.loadCustomLrc(this@SingAlongActivity, s.id)
                    postRender()
                }
            })
        }
        hScroll.addView(pillRow)
        container.addView(hScroll)

        container.addView(TextView(this).apply {
            text = song.titleEn
            textSize = 18.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor(if (palette.isDark) "#FDE047" else "#1E3A8A")); gravity = Gravity.CENTER
        })
        val trackSummary = when {
            trackStatus.hasAnyVocal && trackStatus.hasAnyBeat -> "🎵 Đã nạp đủ MP3 Ca sĩ & Nhạc nền Beat thật!"
            trackStatus.hasAnyVocal -> "🎵 Đã nạp MP3 Ca sĩ · Beat dùng nhạc nền Piano sẵn có"
            trackStatus.hasAnyBeat -> "🎹 Đã nạp MP3 Beat thật · Bấm '📂 Nạp MP3' để thêm Ca sĩ"
            else -> "${song.titleVi} · Chạm '📂 Nạp MP3' để ghép bài hát tải từ mạng"
        }
        container.addView(TextView(this).apply {
            text = trackSummary
            textSize = 12.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(if (trackStatus.hasAnyVocal || trackStatus.hasAnyBeat) Color.parseColor("#047857") else palette.textSecondary)
            gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(8))
        })

        val stageWrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(196)).apply { bottomMargin = dp(10) }
        }
        stageWrap.addView(TheaterStageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        })

        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(14), dp(12), dp(12))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val bot = RobotMascotView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(98), dp(108)).apply { marginEnd = dp(8) }
            setAccessory(p.equippedAccessory)
            setRobotColor(p.robotColorId)
            setShowPedestal(false)
            setMood(when (playMode) {
                PlayMode.VOCAL -> RobotMascotView.Mood.SINGING
                PlayMode.BEAT, PlayMode.KID_SINGING -> RobotMascotView.Mood.LISTENING
                PlayMode.KID_REPLAY -> RobotMascotView.Mood.STAR_EYES
                else -> RobotMascotView.Mood.HAPPY
            })
        }
        bot.setOnClickListener { bot.bounceCheer(); GlassSoundSynth.play(GlassSoundSynth.Kind.BADGE) }
        mascotView = bot
        castRow.addView(bot)

        val podiumColors = listOf(0, 2, 3)
        song.artKeys.forEachIndexed { idx, ak ->
            val podCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(dp(72), LinearLayout.LayoutParams.WRAP_CONTENT).apply { if (idx < 2) marginEnd = dp(6) }
            }
            val card = SmartVisualCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(64), dp(64))
                bindSpec("ART:$ak", "🎵", false)
            }
            card.setOnClickListener {
                val sx = ObjectAnimator.ofFloat(card, "scaleX", 1f, 1.14f, 1f).setDuration(220L)
                val sy = ObjectAnimator.ofFloat(card, "scaleY", 1f, 1.14f, 1f).setDuration(220L)
                AnimatorSet().apply { playTogether(sx, sy); start() }
                GlassSoundSynth.play(GlassSoundSynth.Kind.POP)
                if (!isActive) wordSpeech.speakEnglish(ak.replace("_", " "))
            }
            podiumCards.add(card)
            podCol.addView(card)
            podCol.addView(View(this).apply {
                background = GlassThemeEngine.candyCard(podiumColors[idx % podiumColors.size], palette.copy(isDark = false), density, 8f)
                layoutParams = LinearLayout.LayoutParams(dp(60), dp(14 + (idx % 2) * 8)).apply { topMargin = dp(2) }
            })
            castRow.addView(podCol)
        }
        stageWrap.addView(castRow)
        container.addView(stageWrap)

        val wrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val cf = ConfettiOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(250))
        }
        confettiView = cf

        val lyricCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#1E2952"), Color.parseColor("#2B1F54"))
            ).apply {
                cornerRadius = 24f * density
                setStroke(dp(2), Color.parseColor("#A78BFA"))
            }
            setPadding(dp(14), dp(10), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        lyricCard.addView(TextView(this).apply {
            text = when (playMode) {
                PlayMode.KID_SINGING -> "🔴 ĐANG THU GIỌNG BÉ HÁT CÙNG NHẠC NỀN!"
                PlayMode.BEAT -> "🎹 CHẾ ĐỘ NHẠC NỀN BEAT KHÔNG LỜI"
                PlayMode.KID_REPLAY -> "🔊 ĐANG PHÁT LẠI BÉ HÁT CÙNG NHẠC"
                else -> "HÁT TIẾNG ANH · KARAOKE MP3/OGG 🎤"
            }
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#78350F"))
            background = GradientDrawable().apply { cornerRadius = 12f * density; setColor(Color.parseColor("#FDE68A")) }
            setPadding(dp(12), dp(3), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
        })

        val swView = SoundwaveVisualizerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38)).apply { bottomMargin = dp(6) }
            setPlaying(isActive)
        }
        soundwaveView = swView
        lyricCard.addView(swView)

        val firstBar = song.bars.first()
        val tvEn = TextView(this).apply {
            text = firstBar.fullLineEn
            textSize = 19.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        val tvVi = TextView(this).apply {
            text = firstBar.fullLineVi
            textSize = 13f; gravity = Gravity.CENTER; setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, dp(3), 0, dp(6))
        }
        tvLyricEn = tvEn
        tvLyricVi = tvVi
        lyricCard.addView(tvEn)
        lyricCard.addView(tvVi)

        val spv = SmilingStarProgressView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(32)).apply { bottomMargin = dp(4) }
            setProgressPct(progressPct)
        }
        starProgressView = spv
        lyricCard.addView(spv)

        val tvSt = TextView(this).apply {
            text = statusBanner.ifBlank { "Chọn 'Ca sĩ hát', 'Nhạc Beat' hoặc 'Bé tự hát' có nhạc nền nhé!" }
            textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FDE047"))
            setPadding(0, dp(2), 0, dp(8))
        }
        tvScoreStatus = tvSt
        lyricCard.addView(tvSt)

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        fun makeModePill(label: String, active: Boolean, isLast: Boolean = false, onTap: () -> Unit) = TextView(this).apply {
            text = label; textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; maxLines = 1
            setTextColor(if (active) Color.parseColor("#1E293B") else Color.parseColor("#F1F5F9"))
            background = GradientDrawable().apply {
                cornerRadius = 12f * density
                setColor(if (active) Color.parseColor("#FDE047") else Color.argb(75, 255, 255, 255))
            }
            setPadding(dp(4), dp(8), dp(4), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (!isLast) marginEnd = dp(5) }
            GlassTouchHelper.attachSpring(this)
            setOnClickListener { GlassSoundSynth.play(GlassSoundSynth.Kind.TICK); onTap() }
        }
        modeRow.addView(makeModePill("🎤 Ca sĩ hát", playMode == PlayMode.VOCAL) {
            if (playMode == PlayMode.VOCAL) { stopAllAudio(); postRender() } else startTrackMode(PlayMode.VOCAL)
        })
        modeRow.addView(makeModePill("🎹 Nhạc Beat", playMode == PlayMode.BEAT) {
            if (playMode == PlayMode.BEAT) { stopAllAudio(); postRender() } else startTrackMode(PlayMode.BEAT)
        })
        modeRow.addView(makeModePill(if (slowMode) "🐢 0.78x ✓" else "🐢 Chậm", slowMode) {
            slowMode = !slowMode
            Toast.makeText(this@SingAlongActivity, if (slowMode) "Đã bật tốc độ hát chậm 0.78x!" else "Đã về tốc độ chuẩn 1.0x!", Toast.LENGTH_SHORT).show()
            if (playMode == PlayMode.VOCAL || playMode == PlayMode.BEAT) startTrackMode(playMode) else postRender()
        })
        modeRow.addView(makeModePill("🎙️ Bé hát", playMode == PlayMode.KID_SINGING, isLast = true) {
            if (playMode == PlayMode.KID_SINGING) {
                KaraokeStudioRecorder.stopRecording()
            } else {
                startKidSingingWithBeat()
            }
        })
        lyricCard.addView(modeRow)

        wrap.addView(lyricCard)
        wrap.addView(cf)
        container.addView(wrap)

        val ctaRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        if (isActive) {
            ctaRow.addView(TextView(this).apply {
                text = if (playMode == PlayMode.KID_SINGING) "⏹ Hát xong rồi · Chấm điểm & Lưu!" else "⏹ Dừng phát nhạc"
                textSize = 17f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.warmButton(density, 20f)
                setPadding(dp(16), dp(14), dp(16), dp(18))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener {
                    if (playMode == PlayMode.KID_SINGING) {
                        KaraokeStudioRecorder.stopRecording()
                    } else {
                        stopAllAudio(); postRender()
                    }
                }
            })
        } else {
            ctaRow.addView(TextView(this).apply {
                text = "▶ Ca sĩ hát"
                textSize = 16.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.greenButton(density, 20f)
                setPadding(dp(12), dp(14), dp(12), dp(18))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { startTrackMode(PlayMode.VOCAL) }
            })
            ctaRow.addView(TextView(this).apply {
                text = "🎙️ Bé hát + Beat"
                textSize = 16.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.accentButton(palette, density, 20f)
                setPadding(dp(12), dp(14), dp(12), dp(18))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.15f)
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { startKidSingingWithBeat() }
            })
        }
        container.addView(ctaRow)

        if (hasKidTake && !isActive) {
            container.addView(TextView(this).apply {
                text = "🔊 Nghe lại bản thu bé hát hòa cùng nhạc nền!"
                textSize = 14.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GlassThemeEngine.pinkButton(density, 18f)
                setPadding(dp(14), dp(12), dp(14), dp(15))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
                GlassTouchHelper.attachSpring(this)
                setOnClickListener { replayKidSingingWithBeat() }
            })
        }
    }
}
