"""Project HerbalMedicineItem's six finished items and original models into the CE pack."""
import argparse
import re

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

# Common's original strings win when present. The other locales have only partial coverage.
FALLBACK = {
    "herbal_salve": (
        ("Herbal Salve", "Apply for 2s to recover 2 hearts over 8s at any hunger level. Does not stack."),
        ("藥草膏", "使用 2 秒，8 秒內恢復 2 顆心。不受飽食度影響，效果不疊加。"),
        ("薬草軟膏", "2秒かけて塗ると、満腹度にかかわらず8秒間でハート2個分回復する。重複不可。")),
    "antidote_powder": (
        ("Antidote Powder", "Use for 2s to cure poison and block it for 15s. Other effects remain."),
        ("止毒散", "使用 2 秒，解除中毒並防止再次中毒 15 秒。保留其他效果。"),
        ("解毒散", "2秒で毒を治し、15秒間再発を防ぐ。他の効果は残る。")),
    "clarity_pill": (
        ("Clarity Pill", "Use for 2s to clear blindness, darkness and nausea. Other effects remain."),
        ("清心丸", "使用 2 秒，解除失明、黑暗及反胃。保留其他效果。"),
        ("清心丸", "2秒で盲目、暗闇、吐き気を取り除く。他の効果は残る。")),
    "warming_medicine": (
        ("Warming Medicine", "Use for 2s to thaw and prevent freezing for 3 minutes."),
        ("溫身藥", "使用 2 秒，消除凍結進度並防止凍結 3 分鐘。"),
        ("温身薬", "2秒で凍結を解除し、3分間凍結を防ぐ。")),
    "cooling_salve": (
        ("Cooling Salve", "Apply for 2s to extinguish. Limits burning to 2s for 1 minute. Fire and lava still hurt."),
        ("清涼膏", "使用 2 秒，立即滅火。1 分鐘內著火時間最多 2 秒，不抵禦火焰及熔岩傷害。"),
        ("清涼軟膏", "2秒かけて塗ると消火し、1分間は炎上が最長2秒になる。火や溶岩のダメージは受ける。")),
    "diving_pill": (
        ("Diving Pill", "Use for 2s to halve air consumption for 2 minutes. You can still drown."),
        ("潛水丸", "使用 2 秒，2 分鐘內氧氣消耗減半。仍會溺水。"),
        ("潜水丸", "2秒で効き、2分間酸素の消費を半減する。溺れる危険は残る。")),
}
EXPECTED = {
    "SALVE": ("herbal_salve", "HERBAL_RECOVERY", 160),
    "ANTIDOTE": ("antidote_powder", "POISON_GUARD", 300),
    "CLARITY": ("clarity_pill", None, 0),
    "WARMING": ("warming_medicine", "WARMTH", 3600),
    "COOLING": ("cooling_salve", "COOLING", 1200),
    "DIVING": ("diving_pill", "BREATH_RESERVE", 2400),
}
DENIALS = {
    "full_health": ("Already at full health.", "生命已滿，無需用藥", "体力は満タンです。"),
    "already_healing": ("Already recovering from the salve.", "藥草正在起效，無需重複用藥", "すでに薬草で回復中です。"),
    "clear_senses": ("Your senses are clear.", "感官正常，無需服用清心丸。", "感覚は正常です。清心丸は必要ありません。"),
}
LOCALES = ("en_us", "zh_tw", "ja_jp", "zh_cn")


def validate_source(registry, source):
    rows = re.findall(r'register\("([a-z_]+)", Kind\.([A-Z_]+)\)', registry)
    if len(rows) != len(EXPECTED) or dict(rows) != {row[0]: kind for kind, row in EXPECTED.items()}:
        raise ValueError("Review medicine registry or changed item kinds")
    if ".stacksTo(16)" not in registry or "return 40;" not in source:
        raise ValueError("Review medicine stack size or duration")
    if "kind == Kind.SALVE || kind == Kind.COOLING ? ItemUseAnimation.BRUSH : ItemUseAnimation.EAT" not in source:
        raise ValueError("Review medicine use animations")
    effects = re.findall(r"new MobEffectInstance\(RDMedicineEffects\.(\w+)\.builtInHolder\(\),\s*(\d+)\)", source)
    if sorted(effects) != sorted((effect, str(ticks)) for _, effect, ticks in EXPECTED.values() if effect):
        raise ValueError("Review medicine effect IDs or durations")
    return rows


def translation(original, key, fallback, index, column=None):
    if key in original:
        return original[key]
    if index == len(LOCALES) - 1:
        raise ValueError(f"Missing source translation {key}")
    return fallback[index] if column is None else fallback[index][column]


def project(root, check):
    common = root / "common/src"
    java = common / "main/java/cc/thonly" / MOD
    registry = (java / "registry/content/item/RDMedicineItems.java").read_text("utf-8")
    source = (java / "item/medicine/HerbalMedicineItem.java").read_text("utf-8")
    rows = validate_source(registry, source)
    items = resources(root, "assets", "items")
    models = resources(root, "assets", "models")
    languages = resources(root, "assets", "lang")
    assets = {"models": [], "textures": []}
    definitions = {}
    for path, kind in rows:
        key = MOD + ":" + path
        model = MOD + ":item/" + path
        if read_json(items[key]) != {"model": {"type": "minecraft:model", "model": model}}:
            raise ValueError(f"Review medicine item selector {path}")
        if read_json(models[model]) != {"parent": "minecraft:item/generated", "textures": {"layer0": model}}:
            raise ValueError(f"Review medicine model {path}")
        assets["models"].append(models[model].relative_to(common / "generated/resources").as_posix())
        png = f"assets/{MOD}/textures/item/{path}.png"
        if not (common / "main/resources" / png).is_file():
            raise FileNotFoundError(png)
        assets["textures"].append(png)
        salve = kind in {"SALVE", "COOLING"}
        components = {"minecraft:max_stack_size": 16, "minecraft:consumable": {
            "consume_seconds": 2.0, "animation": "brush" if salve else "eat",
            "sound": "minecraft:intentionally_empty", "has_consume_particles": False, "on_consume_effects": []}}
        definitions[key] = {"material": "paper", "model": model, "data": {
            "item_name": f"<!i><lang:item.{MOD}.{path}>", "lore": [f"<!i><gray><lang:tooltip.{MOD}.{path}>"],
            "components": components}}
    translated = {}
    for index, locale in enumerate(LOCALES):
        original = read_json(languages[MOD + ":" + locale])
        fragment = {}
        for path, lines in FALLBACK.items():
            for column, prefix in enumerate(("item", "tooltip")):
                key = f"{prefix}.{MOD}.{path}"
                fragment[key] = translation(original, key, lines, index, column)
        for name, lines in DENIALS.items():
            key = f"message.{MOD}.medicine.{name}"
            fragment[key] = translation(original, key, lines, index)
        translated[locale] = fragment
    sync_fragments(root, "medicine", {"items": definitions}, assets, translated, check=check)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    project(ROOT, parser.parse_args().check)
