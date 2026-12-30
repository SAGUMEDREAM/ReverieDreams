"""Compare RDItems prop/weapon registrations against CE and the original local migration audit."""
import hashlib
import re

from content_sources import MOD, read_json


# Index typed registrations, not every class in item/prop and item/weapon. Those packages also contain helpers.
DIRECT = re.compile(r'\bregister(?:Simple)?Item\s*\(\s*"([^"]+)"\s*,\s*'
                    r'(?:\w+\s*->\s*new\s+([\w.]+)\s*\(|([\w.]+)::new\b)')
LUNAR = re.compile(r'\bregisterLunar(Weapon|Magazine)\(LunarWeaponType\.(\w+)\)')
TYPE = re.compile(r'^\s*(\w+)\((\d+),\s*"(\w+)",\s*([^()]+)\)[,;]', re.M)


def declarations(text):
    return {name: [int(number), kind, *(s.strip() for s in values.split(","))]
            for name, number, kind, values in TYPE.findall(text)}


def registrations(base, registry, weapons):
    classes = {}
    for group in ("prop", "weapon"):
        for path in sorted((base / "item" / group).glob("*.java")):
            if path.stem in classes:
                raise ValueError(f"Ambiguous Java item class {path.stem}")
            classes[path.stem] = path
    result = {}

    def add(path, name):
        key = f"{MOD}:{path}"
        if key in result:
            raise ValueError(f"Duplicate special item {key}")
        result[key] = classes[name]

    source = re.sub(r"/\*.*?\*/|//[^\n]*", "", registry, flags=re.S)
    for path, factory, constructor in DIRECT.findall(source):
        name = (factory or constructor).split(".")[-1]
        if name in classes:
            add(path, name)
    for factory, constant in LUNAR.findall(source):
        number, kind, *_ = weapons[constant]
        if factory == "Weapon":
            add(f"lunar_type_{number}_{kind}", "WeaponOfTheMoon")
        else:
            add(f"lunar_type_{number}_magazine", "MagazineItem")
    return result


def compare_lunar(original, paper):
    fields = ("number", "kind", "capacity", "shotInterval", "reloadTicks", "damage", "pellets", "speed",
              "spread", "recoil", "lifetime", "automatic")
    if not original or not paper:
        raise ValueError("Review LunarWeaponType declarations")
    delta = []
    for name in sorted(original.keys() | paper.keys()):
        if name not in original or name not in paper:
            delta.append({"type": name, "mod": original.get(name), "paper": paper.get(name)})
            continue
        for field, left, right in zip(fields, original[name], paper[name], strict=True):
            if left != right:
                delta.append({"type": name, "field": field, "mod": left, "paper": right})
    return delta


def _class_rules(java, method, parent=None):
    body = re.search(rf"\bboolean\s+{method}\s*\(\s*Item\s+item\s*\)\s*\{{\s*return\s+([^;]+);\s*\}}", java)
    if body:
        terms = [term.strip() for term in body[1].split("||")]
        if parent and terms[0] == parent + "(item)":
            terms.pop(0)
        elif parent:
            raise ValueError(f"Review inherited policy in {method}")
        classes = [re.fullmatch(r"item\s+instanceof\s+(\w+)", term) for term in terms]
        if all(classes):
            return {match[1] for match in classes}
    raise ValueError(f"Review source weapon policy {method}")


def maintenance(current, defined, mod, paper, weapons):
    """Compare declared policies, not every possible repair ingredient or anvil outcome."""
    mod, paper = [re.sub(r"/\*.*?\*/|//[^\n]*", "", text, flags=re.S) for text in (mod, paper)]
    keep = _class_rules(mod, "keepsBrokenItem")
    repair = keep | _class_rules(mod, "canRepair", "keepsBrokenItem")
    by_type = {p.stem for p in current.values()}
    # Guard this deliberately narrow parser: a new expression must never read as an empty policy.
    branch = re.search(r"\bboolean\s+keepsBroken\(String path\)\s*\{\s*return switch\s*\(path\)\s*\{\s*"
                       r'case\s+("[a-z0-9_./-]+"(?:,\s*"[a-z0-9_./-]+")*)\s*->\s*true;\s*'
                       r"default\s*->\s*LunarWeaponType\.weapon\(path\)\s*!=\s*null;\s*\};\s*\}", paper)
    extra = re.search(r'if\s*\(!keepsBroken\(path\)((?:\s*&&\s*!path\.equals\("[a-z0-9_./-]+"\))+)\)'
                      r'\s*return List\.of\(\);', paper)
    if not branch or not extra:
        raise ValueError("Review Paper WeaponMaintenance keep and repair clauses")

    def literal_ids(clause):
        return {f"{MOD}:{value}" for value in re.findall(r'"([^"]+)"', clause)}

    retained = literal_ids(branch[1]) | {f"{MOD}:lunar_type_{n}_{kind}" for n, kind, *_ in weapons.values()}
    repairable = retained | literal_ids(extra[1])
    differences, pending = [], []
    for key, path in sorted(current.items()):
        source = {"keep": path.stem in keep, "repair": path.stem in repair}
        actual = {"keep": key in retained, "repair": key in repairable}
        if key not in defined and source["repair"]:
            pending.append(key)
        elif key in defined and source != actual:
            differences.append({"id": key, "mod": source, "paper": actual})
    return {
        "maintenanceDifferences": differences,
        "maintenancePending": pending,
        "maintenanceUnmappedClasses": sorted(repair - by_type),
        "maintenanceUnknownIds": sorted(repairable - current.keys()),
    }


def audit_special_items(root, configured):
    base = root / "common/src/main/java/cc/thonly" / MOD
    paper = root / "paper/src/main"
    original = declarations((base / "item/weapon/LunarWeaponType.java").read_text("utf8"))
    server = declarations((paper / "java/cc/thonly" / MOD / "paper/specialweapons/LunarWeaponType.java").read_text("utf8"))
    current = registrations(base, (base / "registry/content/item/RDItems.java").read_text("utf8"), original)
    old = read_json(paper / "resources/migration/specialitems-domain.json")["registryAudit"]
    baseline = {row["id"]: row for row in old}
    if not current or len(baseline) != len(old):
        raise ValueError("Review special item registration audit")
    rows = []
    edited = []
    for key, path in sorted(current.items()):
        previous = baseline.get(key)
        raw = path.read_bytes().replace(b"\r\n", b"\n")
        digest = hashlib.sha256(raw).hexdigest()
        row = {"id": key, "source": path.relative_to(root).as_posix(), "sourceSha256": digest,
               "defined": key in configured}
        if previous and previous["sourceSha256"] != digest:
            edited.append(key)
        rows.append(row)
    return {
        "source": len(current), "matched": len(current.keys() & configured.keys()),
        "missing": [entry["id"] for entry in rows if not entry["defined"]],
        "addedSinceSnapshot": sorted(current.keys() - baseline.keys()),
        "removedSinceSnapshot": sorted(baseline.keys() - current.keys()),
        "sourceChangedSinceSnapshot": edited,
        "lunarFieldDifferences": compare_lunar(original, server),
        **maintenance(current, configured, (base / "item/weapon/WeaponMaintenance.java").read_text("utf8"),
                      (paper / "java/cc/thonly" / MOD / "paper/specialweapons/WeaponMaintenance.java").read_text("utf8"),
                      server),
        "rows": rows,
    }
