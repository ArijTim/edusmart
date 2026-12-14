"""Assemble docs/EDUSMART_GUIDE.md from docs/guide-src/*.md.

- Inlines the real Flyway migration in Chapter 5 so the guide never drifts from the schema.
- Recomputes the interview question counts per level.
Also writes docs/INTERVIEW_QUESTIONS.md (Chapter 20).
Run: python docs/build-guide.py
"""
import pathlib
import re

DOCS = pathlib.Path(__file__).resolve().parent
ROOT = DOCS.parent
LEVELS = [("🟢", "Beginner"), ("🟡", "Intermediate"), ("🔴", "Advanced"),
          ("🧩", "Real-world scenario"), ("🏛", "Architectural decision")]


def main() -> None:
    text = "".join(p.read_text(encoding="utf-8") for p in sorted((DOCS / "guide-src").glob("*.md")))

    def include(match: re.Match) -> str:
        path = ROOT / match.group(1)
        lang = "sql" if path.suffix == ".sql" else ""
        return f"```{lang}\n{path.read_text(encoding='utf-8').rstrip()}\n```"

    text = re.sub(r"<!-- INCLUDE:(.+?) -->", include, text)
    heads = re.findall(r"^### [A-L]\d+\..*$", text, re.M)
    counts = " · ".join(f"{e} {sum(e in h for h in heads)} {name}" for e, name in LEVELS)
    text = text.replace("COUNTS_PLACEHOLDER", f"{counts} — {len(heads)} questions")
    (DOCS / "EDUSMART_GUIDE.md").write_text(text, encoding="utf-8")
    # docs/INTERVIEW_QUESTIONS.md is Chapter 20 extracted as a standalone file (single source of truth).
    chapter = text[text.index("# Chapter 20"):]
    header = ("# EduSmart — Interview Questions\n\n> Generated from Chapter 20 of `EDUSMART_GUIDE.md` by "
              "`docs/build-guide.py`. Edit `docs/guide-src/`, not this file.\n\n")
    (DOCS / "INTERVIEW_QUESTIONS.md").write_text(header + chapter.split("\n", 1)[1], encoding="utf-8")
    print(f"EDUSMART_GUIDE.md written: {len(text.splitlines())} lines, {len(heads)} questions; INTERVIEW_QUESTIONS.md written")


if __name__ == "__main__":
    main()
