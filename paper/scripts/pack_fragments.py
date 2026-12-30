"""One writer for Paper-only CraftEngine declarations and references to existing Mod resources."""
import json
import re

import yaml

from content_sources import CONFIGURATION, definitions


def sync_fragments(root, group, config, assets, languages, *, check):
    if not re.fullmatch(r"[a-z][a-z0-9-]*", group):
        raise ValueError(group)
    ce = root / "paper/src/main/craftengine"
    target = root / CONFIGURATION / f"{group}.yml"
    existing = definitions(root, exclude=target)
    for category, entries in config.items():
        duplicate = existing[category].keys() & entries.keys()
        if duplicate:
            raise ValueError(f"Duplicate {category} already registered: {sorted(duplicate)}")
    if set(languages) != {"en_us", "zh_cn", "zh_tw", "ja_jp"}:
        raise ValueError(f"Incomplete translations for {group}")
    files = {target: yaml.safe_dump(config, allow_unicode=True, sort_keys=False)}
    fragments = {ce / f"translations-{group}" / f"{lang}.json": rows for lang, rows in languages.items()}
    if assets is not None:
        fragments[ce / f"{group}-shared-assets.json"] = assets
    for path, contents in fragments.items():
        files[path] = json.dumps(contents, indent=2, ensure_ascii=False) + "\n"
    changed = []
    for path, output in files.items():
        if path.exists() and path.read_text(encoding="utf-8") == output:
            continue
        changed.append(path.relative_to(root))
        if not check:
            path.parent.mkdir(exist_ok=True)
            path.write_text(output, encoding="utf-8", newline="\n")
    counts = " ".join(f"{key}={len(entries)}" for key, entries in config.items())
    print(f"{group} {counts} languages={len(languages)} changed={len(changed)}")
    if check and changed:
        raise SystemExit(f"Stale {group} inputs: {changed}")
