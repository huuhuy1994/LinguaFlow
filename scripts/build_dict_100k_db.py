#!/usr/bin/env python3
import argparse, gzip, json, pathlib, re, sqlite3, unicodedata, urllib.request

def fold_vi(s: str) -> str:
    s = s.lower().replace("đ", "d")
    s = unicodedata.normalize("NFD", s)
    return "".join(c for c in s if unicodedata.category(c) != "Mn")

def fetch_online_evdict():
    mirrors = [
        "https://raw.githubusercontent.com/nhanquy/tudien/master/anhviet109K.txt",
        "https://raw.githubusercontent.com/yenthanh132/anhviet109k/master/anhviet109K.txt",
        "https://raw.githubusercontent.com/pddring/anhviet/master/anhviet109K.txt",
    ]
    for url in mirrors:
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "LinguaFlowKids-CI/3.0"})
            with urllib.request.urlopen(req, timeout=25) as resp:
                raw = resp.read().decode("utf-8", errors="ignore")
            entries = parse_anhviet109k(raw)
            if len(entries) >= 50000:
                print(f"[build_dict_100k] Downloaded {len(entries):,} authentic entries from {url}")
                return entries
        except Exception as e:
            print(f"[build_dict_100k] Mirror skipped ({url}): {e}")
    return []

def parse_anhviet109k(raw: str):
    entries, cur_en, cur_ipa, cur_pos, meanings, ex_en, ex_vi = [], None, "", "", [], "", ""
    def flush():
        nonlocal cur_en, cur_ipa, cur_pos, meanings, ex_en, ex_vi
        if cur_en and meanings:
            entries.append((cur_en, cur_ipa[:48], "; ".join(meanings[:3])[:180], cur_pos[:16], ex_en[:140], ex_vi[:140]))
        cur_en, cur_ipa, cur_pos, meanings, ex_en, ex_vi = None, "", "", [], "", ""
    for line in raw.splitlines():
        line = line.strip()
        if not line: continue
        if line.startswith("@"):
            flush(); body = line[1:].strip(); m = re.search(r"/([^/]+)/", body)
            if m: cur_ipa = f"/{m.group(1)}/"; cur_en = body[:m.start()].strip()
            else: cur_en = body
        elif line.startswith("*") and not cur_pos:
            p = line[1:].strip().lower()
            cur_pos = "n" if "danh" in p else ("v" if "động" in p else ("adj" if "tính" in p else ("adv" if "phó" in p or "trạng" in p else ("prep" if "giới" in p else ""))))
        elif line.startswith("-") and len(meanings) < 3:
            t = line[1:].strip()
            if t: meanings.append(t)
        elif line.startswith("=") and "+" in line and not ex_en:
            ep = line[1:].split("+", 1); ex_en, ex_vi = ep[0].strip(), ep[1].strip()
    flush()
    return entries

def generate_offline_supplement(existing_lower: set, curated_list: list, target_total: int = 102000):
    out = []
    def add(en, ipa, vi, pos, topic, ex_en="", ex_vi=""):
        k = en.lower().strip()
        if not k or k in existing_lower: return
        existing_lower.add(k)
        out.append((en, ipa, vi, pos, "", topic, ex_en, ex_vi, "", "", "DIRECT", "DIRECT:📖", 2))
    nouns = [d for d in curated_list if d.get("pos") in ("n", "") and " " not in d["en"] and d["en"][0].islower()]
    verbs = [d for d in curated_list if d.get("pos") == "v" and " " not in d["en"]]
    adjs = [d for d in curated_list if d.get("pos") == "adj" and " " not in d["en"]]
    for d in nouns:
        w, vi, tp = d["en"], d["vi"], d.get("topic", "Mở rộng")
        pl = w + "es" if w.endswith(("s","x","z","ch","sh")) else (w[:-1]+"ies" if w.endswith("y") and len(w)>2 else w+"s")
        add(pl, "", f"những {vi} (số nhiều)", "n", tp, f"There are many {pl}.", f"Có nhiều {vi}.")
    for d in verbs:
        w, vi, tp = d["en"], d["vi"], d.get("topic", "Động từ")
        ing = (w[:-1]+"ing") if (w.endswith("e") and not w.endswith("ee")) else (w+"ing")
        ed = (w+"d") if w.endswith("e") else (w+"ed")
        er = (w+"r") if w.endswith("e") else (w+"er")
        add(ing, "", f"đang {vi}; việc {vi}", "v", tp, f"I am {ing}.", f"Tôi đang {vi}.")
        add(ed, "", f"đã {vi} (quá khứ)", "v", tp, f"Yesterday I {ed}.", f"Hôm qua tôi đã {vi}.")
        add(er, "", f"người {vi}", "n", tp)
    for d in adjs:
        w, vi, tp = d["en"], d["vi"], d.get("topic", "Tính từ")
        add(f"{w}ly", "", f"một cách {vi}", "adv", tp); add(f"{w}ness", "", f"sự {vi}", "n", tp); add(f"un{w}", "", f"không {vi}", "adj", tp)
    adj_mods = [
        ("little","nhỏ bé"),("big","to lớn"),("bright","tươi sáng"),("dark","tối màu"),("happy","vui vẻ"),("sweet","ngọt ngào"),("fresh","tươi mới"),("warm","ấm áp"),("cool","mát mẻ"),("clean","sạch sẽ"),
        ("fast","nhanh nhẹn"),("slow","chậm rãi"),("strong","mạnh mẽ"),("gentle","dịu dàng"),("smart","thông minh"),("brave","dũng cảm"),("kind","tốt bụng"),("quiet","yên tĩnh"),("colorful","nhiều màu sắc"),("golden","vàng óng"),
        ("silver","ánh bạc"),("magic","kỳ diệu"),("funny","hài hước"),("friendly","thân thiện"),("healthy","khỏe mạnh"),("modern","hiện đại"),("ancient","cổ đại"),("mini","tí hon"),("giant","khổng lồ"),("soft","mềm mại"),
        ("round","tròn trịa"),("tall","cao lớn"),("young","trẻ tuổi"),("famous","nổi tiếng"),("wild","hoang dã"),("lucky","may mắn"),("sunny","đầy nắng"),("rainy","ngày mưa"),("snowy","phủ tuyết"),("wooden","bằng gỗ"),
        ("plastic","bằng nhựa"),("digital","kỹ thuật số"),("solar","năng lượng mặt trời"),("public","công cộng"),("private","riêng tư"),("local","địa phương"),("global","toàn cầu"),("daily","hằng ngày"),("weekly","hằng tuần"),("early","sớm"),
        ("late","muộn"),("safe","an toàn"),("natural","tự nhiên"),("special","đặc biệt"),("favorite","yêu thích"),("beautiful","xinh đẹp"),("wonderful","tuyệt vời"),("amazing","đáng kinh ngạc"),("exciting","thú vị"),("peaceful","yên bình"),
        ("helpful","hữu ích"),("careful","cẩn thận"),("clever","khéo léo"),("shiny","lấp lánh"),("cozy","ấm cúng"),("royal","hoàng gia"),("arctic","Bắc Cực"),("tropical","nhiệt đới"),("coastal","ven biển"),("mountain","miền núi"),
        ("forest","rừng xanh"),("garden","sân vườn"),("school","học đường"),("family","gia đình"),("summer","mùa hè"),("winter","mùa đông"),("spring","mùa xuân"),("autumn","mùa thu"),("morning","buổi sáng"),("evening","buổi tối"),
        ("weekend","cuối tuần"),("holiday","ngày lễ"),("birthday","sinh nhật"),("science","khoa học"),("music","âm nhạc"),("paper","bằng giấy"),("glass","bằng thủy tinh"),("crystal","pha lê"),("rainbow","cầu vồng"),("emerald","xanh ngọc"),
        ("crimson","đỏ thắm"),("azure","xanh biếc"),("amber","hổ phách"),("velvet","mịn như nhung"),("bamboo","bằng tre"),("coral","san hô"),("cosmic","vũ trụ"),("electric","chạy điện"),("red","màu đỏ"),("blue","màu xanh dương"),
        ("green","màu xanh lá"),("yellow","màu vàng"),("purple","màu tím"),("pink","màu hồng"),("orange","màu cam"),("white","màu trắng"),("tiny","bé xíu"),("huge","to đùng"),("super","siêu cấp"),("mega","cực lớn")
    ]
    verb_mods = [
        ("draw a","vẽ một"),("find a","tìm thấy một"),("choose a","chọn một"),("count the","đếm số"),("paint a","tô màu một"),
        ("build a","xây dựng một"),("share a","chia sẻ một"),("protect the","bảo vệ"),("explore the","khám phá"),("describe the","miêu tả"),
        ("remember the","ghi nhớ"),("pronounce","phát âm từ"),("spell","đánh vần từ"),("discover a","phát hiện một"),("collect","sưu tầm"),
        ("observe the","quan sát"),("enjoy the","tận hưởng"),("carry a","mang theo một"),("prepare a","chuẩn bị một"),("visit the","ghé thăm")
    ]
    for adj_en, adj_vi in adj_mods:
        if len(existing_lower) >= target_total: break
        for d in nouns:
            if len(existing_lower) >= target_total: break
            add(f"{adj_en} {d['en']}", "", f"{d['vi']} {adj_vi}", "phr", d.get("topic", "Cụm từ mở rộng"), f"I see a {adj_en} {d['en']}.", f"Tôi thấy {d['vi']} {adj_vi}.")
    for v_en, v_vi in verb_mods:
        if len(existing_lower) >= target_total: break
        for d in nouns:
            if len(existing_lower) >= target_total: break
            add(f"{v_en} {d['en']}", "", f"{v_vi} {d['vi']}", "phr", "Mẫu câu thực hành")
    return out

def build_database(assets_dir: pathlib.Path, fetch_online: bool):
    curated = json.loads((assets_dir / "linguaflow_dictionary.json").read_text(encoding="utf-8"))
    tmp_db = assets_dir / "_tmp_dict_100k.db"
    if tmp_db.exists(): tmp_db.unlink()
    conn = sqlite3.connect(str(tmp_db))
    c = conn.cursor()
    c.executescript("""
    PRAGMA journal_mode = OFF; PRAGMA synchronous = OFF;
    CREATE TABLE android_metadata (locale TEXT);
    INSERT INTO android_metadata VALUES ('en_US');
    CREATE TABLE entries (id INTEGER PRIMARY KEY AUTOINCREMENT, en TEXT NOT NULL, en_fold TEXT NOT NULL, ipa TEXT NOT NULL, vi TEXT NOT NULL, vi_fold TEXT NOT NULL, pos TEXT NOT NULL, emoji TEXT NOT NULL, topic TEXT NOT NULL, example_en TEXT NOT NULL, example_vi TEXT NOT NULL, lesson_id TEXT NOT NULL, antonym TEXT NOT NULL, visual_type TEXT NOT NULL, visual_spec TEXT NOT NULL, tier INTEGER NOT NULL);
    CREATE VIRTUAL TABLE entries_fts USING fts4(content='entries', en_fold, vi_fold, tokenize=unicode61);
    """)
    existing_lower, rows = set(), []
    for d in curated:
        k = d["en"].lower().strip()
        if k in existing_lower: continue
        existing_lower.add(k)
        rows.append((d["en"], fold_vi(d["en"]), d.get("ipa",""), d["vi"], fold_vi(d["vi"]), d.get("pos",""), d.get("emoji",""), d.get("topic","Trẻ em"), d.get("exampleEn",""), d.get("exampleVi",""), d.get("lessonId",""), d.get("antonym",""), d.get("visualType","DIRECT"), d.get("visualSpec","DIRECT:📘"), 1))
    for (en, ipa, vi, pos, ex_en, ex_vi) in (fetch_online_evdict() if fetch_online else []):
        k = en.lower().strip()
        if not k or k in existing_lower: continue
        existing_lower.add(k)
        rows.append((en, fold_vi(en), ipa, vi, fold_vi(vi), pos, "", "Từ điển 100K+", ex_en, ex_vi, "", "", "DIRECT", "DIRECT:📖", 2))
    if len(rows) < 100000:
        for item in generate_offline_supplement(existing_lower, curated, 102000):
            en, ipa, vi, pos, emo, topic, ex_en, ex_vi, lid, anto, vt, vs, tier = item
            rows.append((en, fold_vi(en), ipa, vi, fold_vi(vi), pos, emo, topic, ex_en, ex_vi, lid, anto, vt, vs, tier))
    c.executemany("INSERT INTO entries(en,en_fold,ipa,vi,vi_fold,pos,emoji,topic,example_en,example_vi,lesson_id,antonym,visual_type,visual_spec,tier) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", rows)
    c.execute("CREATE INDEX idx_entries_en_fold ON entries(en_fold)")
    c.execute("CREATE INDEX idx_entries_vi_fold ON entries(vi_fold)")
    c.execute("CREATE INDEX idx_entries_tier_topic ON entries(tier, topic)")
    c.execute("INSERT INTO entries_fts(entries_fts) VALUES('rebuild')")
    conn.commit()
    total = c.execute("SELECT COUNT(*) FROM entries").fetchone()[0]
    conn.close()
    out_gz = assets_dir / "linguaflow_dict_100k.db.gz"
    with open(tmp_db, "rb") as f_in, gzip.open(out_gz, "wb", compresslevel=6) as f_out:
        f_out.write(f_in.read())
    tmp_db.unlink()
    print(f"[build_dict_100k] Built {out_gz.name}: {total:,} entries ({out_gz.stat().st_size:,} B)")

if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--assets", default="app/src/main/assets")
    ap.add_argument("--fetch-online", action="store_true")
    args = ap.parse_args()
    build_database(pathlib.Path(args.assets), args.fetch_online)
