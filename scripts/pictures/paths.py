"""Đường dẫn dùng chung và phần chuẩn bị thư mục làm việc (work/, không đưa vào git)."""
import gzip, os, pathlib, zipfile
HERE = pathlib.Path(__file__).resolve().parent
REPO = str(HERE.parent.parent) + '/'
ASSETS = REPO + 'app/src/main/assets/'
WORDS = str(HERE / 'words') + '/'
WORK = os.environ.get('PICTURES_WORK', str(HERE / 'work')).rstrip('/') + '/'
MODULES = WORK + 'node_modules/'
MULBERRY = WORK + 'mulberry-symbols-master/'


def prepare():
    os.makedirs(WORK + 'png', exist_ok=True)
    for name, out in (('linguaflow_dict_100k.db.gz', 'd.db'), ('linguaflow_lessons_1000.db.gz', 'les.db')):
        with open(WORK + out, 'wb') as f: f.write(gzip.decompress(open(ASSETS + name, 'rb').read()))
    if not os.path.isdir(WORK + 'art'):
        with zipfile.ZipFile(ASSETS + 'linguaflow_art_25d_v90.zip') as z: z.extractall(WORK + 'art')


prepare()
