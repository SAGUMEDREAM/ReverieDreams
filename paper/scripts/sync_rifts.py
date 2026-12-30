"""Sync the gap ball and the vanilla potion adapter with their original altar inputs."""
import argparse
import re
from pathlib import Path

from content_sources import MOD, ROOT, read_json, resources
from pack_fragments import sync_fragments

BALL = f"{MOD}:gap_ball"
NAME = f"item.{MOD}.gap_ball"
POTION = f"{MOD}:kanju_kusuri"
POTION_NAME = "item.minecraft.potion.effect.kanju_kusuri"
# The effect registry uses kansuri, while the potion has the kusuri spelling.
EFFECT_NAME = f"effect.{MOD}.kanju_kansuri"
LOCALES = ("zh_cn", "en_us", "ja_jp", "zh_tw")
DIALOG = "dialog.gap."


def kanju_output(output):
    return output == {"id": "minecraft:potion", "count": 1,
                      "components": {"minecraft:potion_contents": {"potion": POTION}}}


# Use the source whenever present. Earlier translations do not include the destination manager.
FALLBACKS = {
    "action.clear": ("[Clear]", "[消去]", "[清除]"),
    "action.record": ("[Record]", "[記録]", "[記錄]"),
    "button.back": ("Back to destinations", "行き先の選択に戻る", "返回目標選擇"),
    "button.close": ("Close", "閉じる", "關閉"),
    "button.manage": ("Manage locations", "記録した場所の管理", "管理記錄位置"),
    "cleared": ("Cleared slot %s.", "スロット%sを消去しました。", "已清除槽位 %s"),
    "current_target": ("Current destination %s", "現在の行き先　%s", "目前目標 %s"),
    "dimension_missing": ("Destination world %s is missing.", "行き先のワールド%sが見つかりません。", "找不到隙間目標世界 %s"),
    "hint.main": ("Select a name to set your destination. Open Manage locations to save or clear one.",
                  "行き先の名前を選択します。記録や消去は「記録した場所の管理」で行えます。",
                  "點擊目標名稱選擇，在「管理記錄位置」中記錄或清除。"),
    "hint.manage": ("Record your current position or clear an existing slot.",
                    "現在地を記録するか、記録済みの場所を消去します。", "把目前位置記錄到槽位，或清除已有槽位。"),
    "invalid_data": ("Invalid destination data %s", "行き先のデータが壊れています。%s", "隙間目標資料損壞 %s"),
    "no_target": ("Record and choose a destination first.", "まず行き先を記録して選んでください。", "請先記錄並選擇位置。"),
    "not_in_hand": ("Hold the gap ball in your hand.", "隙間の球を手に持ってください。", "隙間之球不在手中。"),
    "not_recorded": ("\nNo recorded location", "\n未記録", "\n尚未記錄位置"),
    "opened": ("A gap to %s is open for 30 seconds.", "%sへの隙間を30秒間開きました。", "隙間已展開，目標 %s（30 秒內進入即可傳送）"),
    "recorded": ("Saved your position to slot %s.", "スロット%sに現在地を記録しました。", "已記錄目前位置至槽位 %s"),
    "selected": ("Selected slot %s – %s", "行き先%s「%s」を選びました。", "已選擇隙間目標 %s – %s"),
    "selected_name": ("★ %s - %s", "★ %s - %s", "★ %s - %s"),
    "slot.details": ("\nWorld %s  Position %s", "\nワールド %s　座標 %s", "\n世界 %s  座標 %s"),
    "slot.empty": ("Slot %s - Empty", "スロット%s - 未記録", "槽位 %s - 未記錄"),
    "slot.recorded": ("Slot %s - %s", "スロット%s - %s", "槽位 %s - %s"),
    "target.details": ("\nWorld %s\nPosition %s", "\nワールド %s\n座標 %s", "\n世界 %s\n座標 %s"),
    "target.empty": ("%s (Empty)", "%s（未記録）", "%s（未記錄）"),
    "target.normal": ("Destination %s", "行き先%s", "目標 %s"),
    "target.recorded": ("%s - %s", "%s - %s", "%s - %s"),
    "target.selected": ("★ Destination %s", "★ 行き先%s", "★ 目標 %s"),
    "title.manage": ("Manage gap locations", "隙間の記録を管理", "管理隙間記錄"),
    "unselected": ("None selected", "未選択", "未選擇"),
}
LORE = (
    ("Sneak and use to record or select a destination.", "スニークして使用すると行き先を記録・選択できます。", "潛行右鍵記錄或選擇目的地。"),
    ("Use on a block to open a gap. Visit a dimension first to travel there.",
     "ブロックに使うと隙間を開きます。訪れた次元にのみ移動できます。", "右鍵方塊開門，跨維度只能前往自己去過的世界。"),
)


def collect(root):
    folder = root / "common/src/main/java/cc/thonly" / MOD
    items = (folder / "registry/content/item/RDItems.java").read_text(encoding="utf8")
    if not re.search(r'GAP_BALL = registerItem\("gap_ball", props -> new GapBall\(props\s*\.stacksTo\(1\)'
                     r'\s*\.component\(RDDataComponentTypes\.GAP_TARGET_INDEX\.value\(\), 0\)', items):
        raise ValueError("Review gap ball registry")
    potions = (folder / "registry/content/effect/RDPotions.java").read_text(encoding="utf8")
    if 'new Potion("kanju_kusuri", new MobEffectInstance(RDStatusEffects.KANJU_KUSURI.builtInHolder(), 3600, 0))' not in potions:
        raise ValueError("Review Kanju potion duration or type")
    if "MobEffectCategory.BENEFICIAL, 16262179" not in (folder / "effect/KanjuKusuriEffect.java").read_text(encoding="utf8"):
        raise ValueError("Review Kanju potion color")
    recipes = resources(root, "data", "gensokyo_altar_recipe")
    if read_json(recipes[BALL])["output"] != {"count": 1, "id": BALL} or not kanju_output(read_json(recipes[POTION])["output"]):
        raise ValueError("Review gap ball or Kanju potion adapter")
    model = f"{MOD}:item/gap_ball"
    if read_json(resources(root, "assets", "items")[BALL]) != {"model": {"type": "minecraft:model", "model": model}}:
        raise ValueError("Review gap ball item")
    if read_json(resources(root, "assets", "models")[model]) != {"parent": "minecraft:item/generated", "textures": {"layer0": model}}:
        raise ValueError("Review gap ball model")
    texture = f"assets/{MOD}/textures/item/gap_ball.png"
    if not (root / "common/src/main/resources" / texture).is_file():
        raise FileNotFoundError(texture)
    lore = [NAME + f".description.{index}" for index in range(len(LORE))]
    fallback = {DIALOG + key: labels for key, labels in FALLBACKS.items()}
    fallback.update(zip(lore, LORE, strict=True))
    keys = set(fallback) | {NAME, EFFECT_NAME, POTION_NAME, DIALOG + "no_space", DIALOG + "visit_first"}
    lang = resources(root, "assets", "lang")
    labels = {}
    for index, locale in enumerate(LOCALES):
        source = read_json(lang[f"{MOD}:{locale}"])
        labels[locale] = {k: source[k] if k in source or not index else fallback[k][index - 1] for k in sorted(keys)}
        for k, text in labels[locale].items():
            if labels["zh_cn"][k].count("%s") != text.count("%s"):
                raise ValueError(f"Review {locale} placeholders in {k}")
    config = {"items": {BALL: {
        "material": "paper", "model": model,
        "data": {"item_name": f"<!i><lang:{NAME}>", "lore": [f"<!i><gray><lang:{line}>" for line in lore],
                 "components": {"minecraft:max_stack_size": 1,
                                "minecraft:use_cooldown": {"seconds": 5, "cooldown_group": BALL}}},
        "behavior": {"type": BALL},
    }}}
    return config, {"models": [f"assets/{MOD}/models/item/gap_ball.json"], "textures": [texture]}, labels


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    sync_fragments(root, "rifts", *collect(root), check=args.check)


if __name__ == "__main__":
    main()
