#!/usr/bin/env python3
"""Dựng từ điển Anh - Việt ngoại tuyến cho LinguaFlow Kids.

Tầng 1: từ có tranh do ứng dụng biên soạn (linguaflow_dictionary.json).
Tầng 2: từ điển Anh - Việt của Hồ Ngọc Đức (The Free Vietnamese Dictionary Project, giấy phép GNU GPL).

Mặc định lấy lại tầng 2 từ tệp đã dựng sẵn trong kho mã, nên không cần mạng.
Thêm --source <tệp> hoặc --fetch-online để dựng lại tầng 2 từ văn bản gốc.

Từ được xếp sẵn theo bảng chữ cái, nên số thứ tự (id) cũng là vị trí của từ trong danh sách A–Z của ứng dụng.
Tranh của từng từ lấy từ scripts/dictionary/word_pictures.tsv.gz (xem scripts/pictures).

Script không tự ghép thêm từ. Bản cũ làm vậy khi tải thất bại, nên từ điển có cả "goed", "childs", "rainbow voicemail".
"""
import argparse, gzip, json, pathlib, re, sqlite3, sys, unicodedata, urllib.request

SOURCE_URL = "https://raw.githubusercontent.com/yenthanh132/avdict-database-sqlite-converter/master/anhviet109K.txt"
MIN_REAL_ENTRIES = 80000

# Ứng dụng dành cho trẻ em: bỏ nghĩa tục và từ tục.
BAD_VI = re.compile(
    r"thô tục|tục tĩu|chửi|giao cấu|giao hợp|hiếp dâm|cưỡng dâm|cưỡng hiếp|mại dâm|gái điếm|làm đĩ|\bđĩ\b|nhà thổ|nhà chứa|thủ dâm|kê gian|loạn luân"
    r"|dương vật|âm hộ|âm đạo|âm vật|cứt|\bđéo\b|\blồn\b|\bcặc\b|\bbuồi\b|\bđít\b|khiêu dâm|dâm đãng|dâm dục|dâm ô|tình dục|nhục dục|xuất tinh|cương cứng|đồ chó|chó má|tự tử|tự sát", re.I)
BAD_EN = re.compile(r"\b(fuck\w*|shit\w*|cunt\w*|bitch\w*|whore\w*|nigger\w*|slut\w*|penis\w*|vagina\w*|porn\w*|rape[drs]?|rapist\w*|sex|sexy|sexual\w*|bastard\w*|cock-?sucker\w*|masturbat\w*|orgasm\w*|brothel\w*|prostitut\w*|suicid\w*|arse\w*|dildo\w*)\b", re.I)


def fold_vi(s: str) -> str:
    s = unicodedata.normalize("NFD", s.lower().replace("đ", "d"))
    return "".join(c for c in s if unicodedata.category(c) != "Mn")


def tidy(s: str) -> str:
    return re.sub(r"\s+", " ", s.replace("_", " ")).strip(" ;,")


def clip(s: str, n: int) -> str:
    """Cắt ở ranh giới từ để không có chữ cụt."""
    return s if len(s) <= n else s[:n].rsplit(" ", 1)[0].rstrip(" ;,(") + "…"


def part_of_speech(line: str) -> str:
    p = line.lower()
    for key, tag in (("danh từ", "n"), ("động từ", "v"), ("tính từ", "adj"), ("phó từ", "adv"), ("trạng từ", "adv"), ("giới từ", "prep"), ("liên từ", "conj"), ("đại từ", "pron"), ("thán từ", "interj"), ("mạo từ", "art")):
        if key in p: return tag
    return ""


# Dạng bất quy tắc bé hay gặp: "từ gốc: quá khứ [quá khứ phân từ]". Từ điển gốc ghi phiên âm của từ gốc cho các dạng này.
IRREGULAR_VERBS = """be: was were been; become: became; begin: began begun; bite: bit bitten; blow: blew blown; break: broke broken; bring: brought; build: built;
buy: bought; catch: caught; choose: chose chosen; come: came; creep: crept; deal: dealt; dig: dug; do: did done; draw: drew drawn; drink: drank drunk; drive: drove driven; eat: ate eaten;
fall: fell fallen; feed: fed; feel: felt; fight: fought; find: found; fly: flew flown; forget: forgot forgotten; freeze: froze frozen; get: got gotten; give: gave given; go: went gone;
grow: grew grown; hang: hung; have: had; hear: heard; hide: hid hidden; hold: held; keep: kept; kneel: knelt; know: knew known; lead: led; leave: left; lend: lent; lose: lost; make: made;
mean: meant; meet: met; pay: paid; ride: rode ridden; ring: rang rung; rise: rose risen; run: ran; say: said; see: saw seen; sell: sold; send: sent; shake: shook shaken; shine: shone;
shoot: shot; show: shown; sing: sang sung; sink: sank sunk; sit: sat; sleep: slept; slide: slid; speak: spoke spoken; spend: spent; spin: spun; stand: stood; steal: stole stolen; stick: stuck;
sweep: swept; swim: swam swum; swing: swung; take: took taken; teach: taught; tear: tore torn; tell: told; think: thought; throw: threw thrown; understand: understood; wake: woke woken;
wear: wore worn; weep: wept; win: won; write: wrote written"""
IRREGULAR_NOUNS = "child: children; foot: feet; goose: geese; man: men; mouse: mice; ox: oxen; person: people; tooth: teeth; woman: women; leaf: leaves; wolf: wolves; knife: knives; life: lives; wife: wives; shelf: shelves; half: halves; loaf: loaves; thief: thieves; calf: calves; scarf: scarves; policeman: policemen; fireman: firemen; snowman: snowmen"
# Những dạng này còn là một từ khác hẳn (saw: cái cưa), nên giữ thêm nghĩa riêng.
ALSO_A_WORD = {"saw", "left", "found", "felt", "fell", "ground", "rose", "spoke", "bit", "shot", "drunk", "lost", "lives", "leaves", "broke", "lead", "frozen", "broken", "known", "people", "thought", "hidden", "worn", "grown", "done", "gone"}


def is_reference(t: str) -> bool:
    """"(xem) arm" hay "xem arm" là lời dẫn sang mục khác; "xem thường", "xem qua" thì là nghĩa thật."""
    if t.startswith("(xem)"): return True
    m = re.match(r"^xem\s+([A-Za-z'-]+)(?=\s|$|\()", t)
    return bool(m) and m.group(1) not in {"qua", "ra", "sao", "chung"}


def irregular_forms():
    out = {}
    for label, table in (("quá khứ của", IRREGULAR_VERBS), ("số nhiều của", IRREGULAR_NOUNS)):
        for part in table.replace("\n", " ").split(";"):
            root, forms = part.split(":")
            for f in forms.split(): out[f] = (root.strip(), label)
    return out


def parse_anhviet(raw: str, curated: dict):
    """Trả về danh sách (en, ipa, vi, pos, ví dụ en, ví dụ vi). [curated]: nghĩa ngắn của các từ đã biên soạn."""
    blocks = []
    for chunk in re.split(r"(?m)^@", raw.lstrip("\ufeff")):
        lines = [l.strip() for l in chunk.splitlines() if l.strip()]
        if not lines: continue
        m = re.match(r"^(.*?)\s*/\s*([^/]+?)\s*/", lines[0])
        en, ipa = (m.group(1), m.group(2)) if m else (lines[0].split(" /")[0], "")
        # Bỏ phần "- mauz" còn sót và mọi phiên âm có chữ Việt hay dấu ngoặc lẫn vào.
        ipa = ipa.split(" - ")[0].strip(" ,;")
        ipa = f"/{ipa}/" if ipa and not re.search(r"[()\d]", ipa) else ""
        en = tidy(en)
        if en and len(en) <= 60 and re.search(r"[A-Za-z]", en): blocks.append((en, ipa, lines[1:]))

    def read(lines, want=None):
        pos, now, meanings, ex = "", "", [], ("", "")
        for l in lines:
            if l.startswith("*"): now = part_of_speech(l); pos = pos or now
            elif l.startswith("-") and len(meanings) < 3 and (want is None or now == want):
                t = tidy(l.lstrip("- "))
                # Dòng tiêu đề bị ngắt đôi để lại mẩu như "buck) /'sɔ:bʌk/", không phải nghĩa.
                if not t or "/" in t and re.search(r"/\s*$|/[;,]", t) or re.match(r"^[^()]*\)", t) or is_reference(t) or BAD_VI.search(t): continue
                meanings.append(t)
            elif l.startswith("=") and "+" in l and not ex[0]:
                a, b = (tidy(x) for x in l[1:].split("+", 1))
                if a and b and not BAD_VI.search(b) and not BAD_EN.search(a): ex = (clip(a, 140), clip(b, 140))
        return pos, meanings, ex

    by_ipa, base = {}, {}
    for en, ipa, lines in blocks:
        base.setdefault(en.lower(), lines)
        if ipa: by_ipa.setdefault(ipa, []).append(en)

    def short_meaning(root, want=None):
        if root in curated: return curated[root], want or ""
        lines = base.get(root)
        if not lines: return "", ""
        pos, mean, _ = read(lines, want)
        if not mean: pos, mean, _ = read(lines)
        return "; ".join(mean[:2]), pos

    def named_in_head(en, lines):
        return bool(lines) and lines[0].startswith("*") and re.search(rf"(?<![\w-]){re.escape(en)}(?![\w-])", lines[0]) is not None

    irregular, out = irregular_forms(), []
    for en, ipa, lines in blocks:
        if BAD_EN.search(en): continue
        key = en.lower()
        pos, meanings, ex = read(lines)
        if en in irregular:
            root, label = irregular[en]
            want = "v" if label.startswith("quá") else "n"
            mean, _ = short_meaning(root, want)
            own = "; " + "; ".join(meanings[:2]) if en in ALSO_A_WORD and meanings else ""
            if mean: out.append((en, "", clip(f"{label} “{root}”: {mean}{own}", 180), want, "", "")); continue
        see = re.match(r"^\*\s*xem\s+([A-Za-z' -]+)$", lines[0]) if len(lines) == 1 else None
        root = see.group(1).strip().lower() if see else None
        label = "liên quan tới"
        if root is None and named_in_head(en, lines):
            # Mục "children" ghi "số nhiều children" và dùng phiên âm của "child": đây là dạng biến đổi.
            root = next((r.lower() for r in by_ipa.get(ipa, []) if r.lower() != key and base[r.lower()][:1] == lines[:1] and not named_in_head(r, lines)), None)
            if root: label = "dạng khác của"
        if root is None and not meanings:
            # Mục chỉ có lời dẫn "(như) acetylize" hoặc "(xem) go".
            for l in lines:
                ref = re.match(r"^[-*]?\s*\(?(?:xem|như)\)?\s+([A-Za-z' -]+)$", l)
                if ref: root = ref.group(1).strip().lower(); break
        if root and root != key and not BAD_EN.search(root):
            mean, rpos = short_meaning(root)
            if mean: out.append((en, "", clip(f"{label} “{root}”: {mean}", 180), rpos, "", ""))
        elif meanings:
            out.append((en, ipa, clip("; ".join(meanings), 180), pos, *ex))
    return out


def load_prebuilt(gz: pathlib.Path):
    if not gz.exists(): return []
    tmp = gz.with_name("_prebuilt.db")
    tmp.write_bytes(gzip.decompress(gz.read_bytes()))
    try:
        con = sqlite3.connect(str(tmp))
        return con.execute("SELECT en,ipa,vi,pos,example_en,example_vi FROM entries WHERE tier=2 ORDER BY id").fetchall()
    finally:
        con.close(); tmp.unlink()


FORM_OF = re.compile(r"(?:quá khứ|số nhiều|dạng khác)[^“;]*“([^”]+)”")


def load_pictures() -> dict:
    """từ (chữ thường) -> tranh: ART: đúng từ đó, KIN: cùng loại, TOPIC: biểu tượng lĩnh vực."""
    f = pathlib.Path(__file__).resolve().parent / "dictionary" / "word_pictures.tsv.gz"
    return dict(l.split("\t", 1) for l in gzip.decompress(f.read_bytes()).decode("utf-8").splitlines() if "\t" in l)


def load_everyday() -> dict:
    """từ -> (nghĩa thường dùng, có thay hẳn nghĩa gốc không, phiên âm thay thế nếu có)."""
    out = {}
    for line in (pathlib.Path(__file__).resolve().parent / "dictionary" / "everyday.txt").read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"): continue
        en, vi, ipa = (line.split("|") + [""])[:3]
        out[en] = (vi.lstrip("="), vi.startswith("="), ipa)
    return out


def everyday_first(vi: str, usual: str) -> str:
    """Đưa nghĩa thường dùng lên đầu, bỏ những nghĩa gốc trùng lại."""
    key = lambda t: re.sub(r"\([^()]*\)|\s+", " ", t).strip().lower()
    known = {key(p) for m in usual.split(";") for p in [m, *m.split(",")]}
    # Tệp dựng sẵn đã có nghĩa này ở đầu rồi thì không chèn thêm lần nữa
    rest = [m.strip() for m in vi.split(";") if key(m) and key(m) not in known]
    return clip("; ".join([usual, *rest]), 180)


def alphabetical(en: str):
    """Giống hệt DictionaryIndex.compareKeys trong ứng dụng: từ bắt đầu bằng chữ cái đứng trước, còn lại xuống cuối."""
    k = fold_vi(en)
    return (0 if "a" <= k[:1] <= "z" else 1, k, en)


def build_database(assets: pathlib.Path, source, fetch_online: bool):
    out_gz = assets / "linguaflow_dict_100k.db.gz"
    curated = json.loads((assets / "linguaflow_dictionary.json").read_text(encoding="utf-8"))
    short = {d["en"].lower(): d["vi"] for d in curated}
    if source: real = parse_anhviet(pathlib.Path(source).read_text(encoding="utf-8", errors="ignore"), short)
    elif fetch_online:
        try:
            with urllib.request.urlopen(urllib.request.Request(SOURCE_URL, headers={"User-Agent": "LinguaFlowKids/9.2"}), timeout=60) as r:
                real = parse_anhviet(r.read().decode("utf-8", errors="ignore"), short)
        except OSError as e:
            print(f"[build_dict] Không tải được nguồn ({e}), dùng lại dữ liệu có sẵn."); real = load_prebuilt(out_gz)
    else: real = load_prebuilt(out_gz)
    if len(real) < MIN_REAL_ENTRIES:
        sys.exit(f"[build_dict] Chỉ có {len(real):,} mục từ thật (cần ít nhất {MIN_REAL_ENTRIES:,}). Giữ nguyên tệp cũ và dừng lại.")

    pictures, everyday = load_pictures(), load_everyday()
    # Dạng số nhiều hay gặp ("animals") dùng tranh của dạng số ít
    def picture_of(k): return pictures.get(k) or (pictures.get(k[:-1], "") if k.endswith("s") and len(k) > 3 and k in everyday else "")
    has_own = ("NUMBER:", "COLOR:", "SHAPE:", "PLANET:", "CALENDAR:", "CLOCK:", "DIRECTION:", "WEATHER:")
    seen, rows = set(), []
    for d in curated:
        k = d["en"].lower().strip()
        if k in seen: continue
        seen.add(k)
        kind, spec = d.get("visualType", "DIRECT"), d.get("visualSpec", "")
        if not spec.startswith(has_own) and pictures.get(k, "").startswith("ART:"): kind, spec = "DIRECT", pictures[k]
        rows.append((d["en"], d.get("ipa", ""), d["vi"], d.get("pos", ""), d.get("emoji", ""), d.get("topic", "Trẻ em"), d.get("exampleEn", ""), d.get("exampleVi", ""), d.get("lessonId", ""), d.get("antonym", ""), kind, spec, 1))
    for en, ipa, vi, pos, ex_en, ex_vi in real:
        k = en.lower().strip()
        if k in seen: continue
        seen.add(k)
        rows.append((en, ipa, vi, pos, "", "", ex_en, ex_vi, "", "", "", picture_of(k), 2))
    proper = {en.lower(): en for en in everyday if en[0].isupper()}  # từ điển gốc ghi "english"
    names = {r[0] for r in rows}
    for i, r in enumerate(rows):
        en = proper.get(r[0], r[0])
        if r[12] == 2 and en not in everyday and en.lower() in everyday and en.lower() not in names: en = en.lower()  # chỉ có "Real" thì ghi lại thành "real"
        usual = everyday.pop(en, None)
        if usual and r[12] == 2: rows[i] = (en, usual[2] or r[1], usual[0] if usual[1] else everyday_first(r[2], usual[0]), *r[3:])
    have = {r[0] for r in rows}
    rows += [(en, ipa, vi, "", "", "", "", "", "", "", "", picture_of(en.lower()), 2) for en, (vi, _, ipa) in everyday.items() if ipa and en not in have]
    # "went", "mice" dùng tranh của từ gốc: "go", "mouse"
    spec_of = {r[0].lower(): r[11] for r in rows}
    for i, r in enumerate(rows):
        base = FORM_OF.match(r[2])
        spec = spec_of.get(base.group(1).lower(), "") if base and r[0] not in ("meant", "halves") else ""
        if spec.startswith(("ART:", "KIN:")) and not r[11].startswith("ART:"): rows[i] = (*r[:11], spec, r[12])
    rows.sort(key=lambda r: alphabetical(r[0]))

    tmp_db = assets / "_tmp_dict.db"
    if tmp_db.exists(): tmp_db.unlink()
    con = sqlite3.connect(str(tmp_db)); c = con.cursor()
    c.executescript("""
    PRAGMA journal_mode = OFF; PRAGMA synchronous = OFF;
    CREATE TABLE android_metadata (locale TEXT);
    INSERT INTO android_metadata VALUES ('en_US');
    CREATE TABLE entries (id INTEGER PRIMARY KEY, en TEXT NOT NULL, ipa TEXT NOT NULL, vi TEXT NOT NULL, pos TEXT NOT NULL, emoji TEXT NOT NULL, topic TEXT NOT NULL, example_en TEXT NOT NULL, example_vi TEXT NOT NULL, lesson_id TEXT NOT NULL, antonym TEXT NOT NULL, visual_type TEXT NOT NULL, visual_spec TEXT NOT NULL, tier INTEGER NOT NULL);
    """)
    c.executemany("INSERT INTO entries(en,ipa,vi,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec,tier) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)", rows)
    # Danh sách từ có tranh riêng, để trang "Có tranh" mở ra ngay mà không phải đọc hết cả cuốn từ điển.
    pictured = [(i,) for i, r in enumerate(rows, 1) if r[11].startswith(("ART:", *has_own))]
    c.execute("CREATE TABLE pictured (id INTEGER PRIMARY KEY)")
    c.executemany("INSERT INTO pictured VALUES (?)", pictured)
    con.commit()
    con.execute("VACUUM"); con.close()
    with open(tmp_db, "rb") as src, open(out_gz, "wb") as dst:
        with gzip.GzipFile(filename="", mode="wb", fileobj=dst, compresslevel=9, mtime=0) as z: z.write(src.read())
    size = tmp_db.stat().st_size; tmp_db.unlink()
    print(f"[build_dict] {len(rows):,} mục từ ({len(pictured):,} từ có tranh riêng), {out_gz.stat().st_size:,} B nén, {size:,} B khi bung")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--assets", default="app/src/main/assets")
    ap.add_argument("--source", help="đường dẫn tới anhviet109K.txt")
    ap.add_argument("--fetch-online", action="store_true")
    a = ap.parse_args()
    build_database(pathlib.Path(a.assets), a.source, a.fetch_online)
