"""노트(.md) 폴더를 읽어서 서버 없이 볼 수 있는 데모용 데이터(frontend/data/notes.json)를 만든다.

사용법:  python3 scripts/build_demo_data.py <노트가 있는 폴더>   (예: 저장소 맨 위 폴더 .)
         그 폴더 안의 notes/(글)와 menus/(카테고리 순서)를 읽는다.
         GitHub Pages 배포 때 자동으로 실행되어서, 만들어진 data/notes.json 은 저장소에 올리지 않는다.

글 머리말(---)을 읽는 규칙은 백엔드의 글 이전 기능(BlogImportService)과 같다.
  title → 제목, parent → 카테고리, date → 날짜, category → 태그("기타"는 태그 없음)
"""
import json
import re
import sys
import zlib
from pathlib import Path

NO_TAG = "기타"
DEFAULT_ORDER = 999


def split_front_matter(text):
    """맨 위 --- ... --- 머리말과 본문을 나눈다."""
    text = text.replace("\r\n", "\n")
    if not text.startswith("---\n"):
        raise ValueError("머리말(---)이 없어요.")
    end = text.index("\n---", 3)
    header = text[4:end]
    body = text[end + 4:].split("\n", 1)[1] if "\n" in text[end + 4:] else ""
    values = {}
    for line in header.split("\n"):
        key, sep, value = line.partition(":")
        if sep and key.strip():
            values[key.strip()] = value.strip().strip("\"'")
    return values, body.lstrip("\n")


def clean_body(body):
    """블로그 전용 태그({% raw %} 등)가 적힌 줄을 지운다."""
    return re.sub(r"^[ \t]*\{%.*?%\}[ \t]*\n?", "", body, flags=re.M).strip() + "\n"


def read_menu_order(menus_dir):
    order = {}
    for file in sorted(menus_dir.glob("*.md")):
        values, _ = split_front_matter(file.read_text(encoding="utf-8"))
        if "title" in values and values.get("nav_order", "").isdigit():
            order[values["title"]] = int(values["nav_order"])
    return order


def read_fixed_ids():
    """예전에 순서대로 매긴 글 번호. 이미 공유한 주소가 바뀌지 않도록 그대로 쓴다."""
    return json.loads((Path(__file__).resolve().parent / "post_ids.json").read_text(encoding="utf-8"))


def post_id(path, fixed_ids):
    """글 번호를 파일 경로로 정한다. 다른 노트를 추가하거나 지워도 바뀌지 않는다.

    새 글은 폴더마다 정해지는 네 자리 + 파일 이름의 숫자 세 자리. (예: notes/java/02.md → ????002)
    """
    if path in fixed_ids:
        return fixed_ids[path]
    folder, _, name = path.rpartition("/")
    digits = re.findall(r"\d+", name.removesuffix(".md"))
    number = int(digits[-1]) if digits else zlib.crc32(name.encode("utf-8"))
    return (zlib.crc32(folder.encode("utf-8")) % 9000 + 1000) * 1000 + number % 1000


def main(root):
    root = Path(root)
    menu_order = read_menu_order(root / "menus") if (root / "menus").is_dir() else {}
    fixed_ids = read_fixed_ids()
    posts = []
    used_ids = {}
    # notes 폴더가 아직 없으면 글 0개짜리 데이터를 만든다 (화면에는 "아직 글이 없어요"가 보인다)
    for file in sorted((root / "notes").rglob("*.md")) if (root / "notes").is_dir() else []:
        values, body = split_front_matter(file.read_text(encoding="utf-8"))
        path = file.relative_to(root).as_posix()
        number = post_id(path, fixed_ids)
        if number in used_ids:
            raise ValueError(f"글 번호가 겹쳐요. 파일 이름의 숫자를 바꿔 주세요: {used_ids[number]}, {path}")
        used_ids[number] = path
        tag = values.get("category", "")
        posts.append({
            "id": number,
            "title": values["title"],
            "category": values["parent"],
            "tags": [] if not tag or tag == NO_TAG else [tag],
            "content": clean_body(body),
            "writtenOn": values["date"][:10],
        })

    # 카테고리: 메뉴 순서 → 이름 순.
    names = sorted({p["category"] for p in posts}, key=lambda n: (menu_order.get(n, DEFAULT_ORDER), n))
    categories = [{"id": i + 1, "name": n} for i, n in enumerate(names)]

    out = Path(__file__).resolve().parent.parent / "frontend" / "data" / "notes.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps({"categories": categories, "posts": posts}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"카테고리 {len(categories)}개, 글 {len(posts)}개 → {out} ({out.stat().st_size // 1024}KB)")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
