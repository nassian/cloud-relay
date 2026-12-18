#!/usr/bin/env python3
"""Render docs/PRIVACY.md into the in-app string resource and the website policy page.

docs/PRIVACY.md is the single source. Run from the repository root after editing it:

    python3 store/render-privacy.py

PrivacyPolicySyncTest fails when the generated copies are stale.
"""
import html
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "docs/PRIVACY.md"
RESOURCE = ROOT / "app/src/main/res/values/privacy.xml"
SITE = ROOT / "store/site/privacy.html"
LINK = re.compile(r"\[([^\]]+)\]\(([^)]+)\)")
URL = re.compile(r"(?<![\"'>])(https://[^\s<]+)")
ANCHORS = {"Retention and deletion": "deletion"}


def blocks(markdown):
    """Yield (kind, payload) for heading, list and paragraph blocks."""
    for chunk in re.split(r"\n\s*\n", markdown.strip()):
        lines = chunk.splitlines()
        if lines[0].startswith("# "):
            yield "title", lines[0][2:].strip()
        elif lines[0].startswith("## "):
            yield "heading", lines[0][3:].strip()
        elif lines[0].startswith("- "):
            items = []
            for line in lines:
                if line.startswith("- "):
                    items.append(line[2:].strip())
                else:
                    items[-1] += " " + line.strip()
            yield "list", items
        else:
            yield "paragraph", " ".join(line.strip() for line in lines)


def plain(text):
    return LINK.sub(r"\1", text)


def resource_escape(text):
    text = text.replace("\\", "\\\\").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    return text.replace("'", "\\'").replace('"', '\\"')


def render_resource(parsed):
    parts = []
    for kind, payload in parsed:
        if kind == "title":
            continue
        if kind == "list":
            parts.append("\\n".join("• " + resource_escape(plain(item)) for item in payload))
        else:
            parts.append(resource_escape(plain(payload)))
    body = "\\n\\n".join(parts)
    return (
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
        "<!-- Generated from docs/PRIVACY.md by store/render-privacy.py. Do not edit. -->\n"
        "<resources>\n"
        f"    <string name=\"privacy_policy\">{body}</string>\n"
        "</resources>\n"
    )


def inline_html(text):
    out, last = [], 0
    for match in LINK.finditer(text):
        out.append(URL.sub(lambda m: f'<a href="{m.group(1)}">{m.group(1)}</a>', html.escape(text[last:match.start()])))
        out.append(f'<a href="{html.escape(match.group(2))}">{html.escape(match.group(1))}</a>')
        last = match.end()
    out.append(URL.sub(lambda m: f'<a href="{m.group(1)}">{m.group(1)}</a>', html.escape(text[last:])))
    return "".join(out)


def render_site(parsed, page):
    lines = ['<main class="policy"><span class="eyebrow">YOUR PRIVACY</span>']
    for kind, payload in parsed:
        if kind == "title":
            lines[0] += f"<h1>{html.escape(payload)}</h1>"
        elif kind == "heading":
            anchor = ANCHORS.get(payload)
            attribute = f' id="{anchor}"' if anchor else ""
            lines.append(f"<h2{attribute}>{html.escape(payload)}</h2>")
        elif kind == "list":
            lines.append("<ul>" + "".join(f"<li>{inline_html(item)}</li>" for item in payload) + "</ul>")
        else:
            lines.append(f"<p>{inline_html(payload)}</p>")
    main = "\n".join(lines) + "</main>"
    return re.sub(r'<main class="policy">.*?</main>', lambda _: main, page, flags=re.S)


def main():
    parsed = list(blocks(SOURCE.read_text(encoding="utf-8")))
    RESOURCE.write_text(render_resource(parsed), encoding="utf-8")
    SITE.write_text(render_site(parsed, SITE.read_text(encoding="utf-8")), encoding="utf-8")


if __name__ == "__main__":
    main()
