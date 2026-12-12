package com.linguaflow.app.core.data

import android.content.Context
import com.linguaflow.app.core.model.SceneTheme
import org.json.JSONObject

object ExerciseBankRepository {
    data class StoryLine(val en: String, val vi: String)
    data class StoryQuestion(val promptEn: String, val promptVi: String, val answer: String, val options: List<String>, val visualSpec: String)
    data class MiniStory(val id: String, val group: String, val title: String, val vi: String, val sceneTheme: SceneTheme, val artKeys: List<String>, val lines: List<StoryLine>, val questions: List<StoryQuestion>)
    data class PhonicsItem(val letter: String, val en: String, val ipa: String, val vi: String, val visualSpec: String, val emoji: String)
    data class CountColorItem(val kind: String, val promptEn: String, val promptVi: String, val visualSpec: String, val answer: String, val options: List<String>, val speakAfter: String)
    data class SortItem(val en: String, val vi: String, val visualSpec: String)
    data class CategoryPack(val id: String, val leftTitle: String, val rightTitle: String, val left: List<SortItem>, val right: List<SortItem>)
    data class CvcWord(val c1: String, val v: String, val c2: String, val word: String, val ipa: String, val vi: String, val visualSpec: String)
    data class PrepositionItem(val obj: String, val ref: String, val prep: String, val sentence: String, val vi: String, val answer: String)
    data class StorySequenceItem(val titleVi: String, val frames: List<String>, val summaryVi: String)
    data class TalkHint(val en: String, val visualSpec: String, val vi: String)
    data class TalkTurn(val robotEn: String, val robotVi: String, val hints: List<TalkHint>)
    data class AiTalkTopic(val id: String, val title: String, val sceneTheme: SceneTheme, val turns: List<TalkTurn>)

    private var stories: List<MiniStory> = emptyList()
    private var phonics: List<PhonicsItem> = emptyList()
    private var countColor: List<CountColorItem> = emptyList()
    private var categoryPacks: List<CategoryPack> = emptyList()
    private var cvcWords: List<CvcWord> = emptyList()
    private var prepositions: List<PrepositionItem> = emptyList()
    private var storySequences: List<StorySequenceItem> = emptyList()
    private var aiTalkTopics: List<AiTalkTopic> = emptyList()
    @Volatile private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val raw = context.assets.open("linguaflow_exercise_bank.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            loadFromJsonString(raw); initialized = true
        }
    }

    fun loadFromJsonString(jsonStr: String) {
        val root = JSONObject(jsonStr)
        val stArr = root.getJSONArray("stories")
        stories = (0 until stArr.length()).map { i ->
            val o = stArr.getJSONObject(i); val artArr = o.getJSONArray("artKeys"); val lnArr = o.getJSONArray("lines"); val qArr = o.getJSONArray("questions")
            MiniStory(o.getString("id"), o.getString("group"), o.getString("title"), o.getString("vi"), SceneTheme.fromString(o.optString("sceneTheme")),
                (0 until artArr.length()).map { artArr.getString(it) },
                (0 until lnArr.length()).map { idx -> val l = lnArr.getJSONObject(idx); StoryLine(l.getString("en"), l.getString("vi")) },
                (0 until qArr.length()).map { idx -> val q = qArr.getJSONObject(idx); val oa = q.getJSONArray("opts"); StoryQuestion(q.getString("q"), q.getString("qVi"), q.getString("ans"), (0 until oa.length()).map { oa.getString(it) }, q.getString("visual")) })
        }
        val phArr = root.getJSONArray("phonics")
        phonics = (0 until phArr.length()).map { i -> val o = phArr.getJSONObject(i); PhonicsItem(o.getString("letter"), o.getString("en"), o.getString("ipa"), o.getString("vi"), o.getString("visualSpec"), o.optString("emoji", "📘")) }
        val ccArr = root.getJSONArray("countColor")
        countColor = (0 until ccArr.length()).map { i -> val o = ccArr.getJSONObject(i); val oa = o.getJSONArray("options"); CountColorItem(o.getString("kind"), o.getString("promptEn"), o.getString("promptVi"), o.getString("visualSpec"), o.getString("answer"), (0 until oa.length()).map { oa.getString(it) }, o.getString("speakAfter")) }
        val cpArr = root.getJSONArray("categoryPacks")
        categoryPacks = (0 until cpArr.length()).map { i ->
            val o = cpArr.getJSONObject(i)
            fun parseItems(k: String) = o.getJSONArray(k).let { a -> (0 until a.length()).map { idx -> val it = a.getJSONObject(idx); SortItem(it.getString("en"), it.getString("vi"), it.getString("visualSpec")) } }
            CategoryPack(o.getString("id"), o.getString("leftTitle"), o.getString("rightTitle"), parseItems("left"), parseItems("right"))
        }
        root.optJSONArray("cvcWords")?.let { a -> cvcWords = (0 until a.length()).map { i -> val o = a.getJSONObject(i); CvcWord(o.getString("c1"), o.getString("v"), o.getString("c2"), o.getString("word"), o.getString("ipa"), o.getString("vi"), o.getString("visualSpec")) } }
        root.optJSONArray("prepositions")?.let { a -> prepositions = (0 until a.length()).map { i -> val o = a.getJSONObject(i); PrepositionItem(o.getString("obj"), o.getString("ref"), o.getString("prep"), o.getString("sentence"), o.getString("vi"), o.getString("answer")) } }
        root.optJSONArray("storySequences")?.let { a -> storySequences = (0 until a.length()).map { i -> val o = a.getJSONObject(i); val fa = o.getJSONArray("frames"); StorySequenceItem(o.getString("titleVi"), (0 until fa.length()).map { fa.getString(it) }, o.getString("summaryVi")) } }
        root.optJSONArray("aiTalkTopics")?.let { a ->
            aiTalkTopics = (0 until a.length()).map { i ->
                val o = a.getJSONObject(i); val ta = o.getJSONArray("turns")
                AiTalkTopic(o.getString("id"), o.getString("title"), SceneTheme.fromString(o.optString("sceneTheme")),
                    (0 until ta.length()).map { k -> val t = ta.getJSONObject(k); val ha = t.getJSONArray("hints"); TalkTurn(t.getString("robotEn"), t.getString("robotVi"), (0 until ha.length()).map { j -> val h = ha.getJSONObject(j); TalkHint(h.getString("en"), h.getString("visualSpec"), h.getString("vi")) }) })
            }
        }
    }

    fun getAllStories() = stories
    fun getStoriesForGroup(g: String) = stories.filter { it.group == g }.ifEmpty { stories }
    fun getStory(id: String) = stories.firstOrNull { it.id == id }
    fun getAllPhonics() = phonics
    fun getAllCountColor() = countColor
    fun getAllCategoryPacks() = categoryPacks
    fun getAllCvcWords() = cvcWords
    fun getAllPrepositions() = prepositions
    fun getAllStorySequences() = storySequences
    fun getAllAiTalkTopics() = aiTalkTopics
}
