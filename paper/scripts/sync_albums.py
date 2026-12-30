"""Project registered record items into CE and bind them to their original jukebox songs."""
import argparse
from pathlib import Path
import re

from content_sources import MOD, ROOT, definitions, read_json, resources
from pack_fragments import sync_fragments


def registrations(package):
    source = (package / "registry/content/item/RDItems.java").read_text("utf8")
    jukebox = (package / "registry/content/sound/RDJukeboxSongs.java").read_text("utf8")
    album = (package / "item/base/AlbumItem.java").read_text("utf8")
    loot = (package / "loot/RDLootModifies.java").read_text("utf8").split(
        "void registerDiscChestDrops(", 1)[1].split("\n    }", 1)[0]
    if (".stacksTo(1).rarity(Rarity.UNCOMMON).overrideDescription(Items.MUSIC_DISC_5.getDescriptionId())" not in album
            or "ITEMS.add(this)" not in album or "item : AlbumItem.ITEMS" not in loot
            or "randomChance(0.2f)" not in loot or "setWeight(8)" not in loot
            or "ConstantValue.exactly(1)" not in loot):
        raise ValueError("Review album data and common chest pool")
    songs = re.findall(r'JukeBoxEntry\s+(\w+)\s*=\s*createJukeBoxEntry\("([a-z0-9_/-]+)",\s*(\d+),\s*(\d+)\)', jukebox)
    by_field = {key: (name, int(seconds), int(output)) for key, name, seconds, output in songs}
    rows = re.findall(r'registerAlbum\("([a-z0-9_-]+)",\s*props -> new AlbumItem\(props\.jukeboxPlayable\('
                      r'RDJukeboxSongs\.(\w+)\.getJukeboxSongKey\(\)\)\)', source)
    if (not rows or len(rows) != source.count('registerAlbum("') or len(songs) != len(by_field)
            or len(set(x for x, _ in rows)) != len(rows) or sorted(k for _, k in rows) != sorted(by_field)):
        raise ValueError("Review album to jukebox key mappings")
    return [(item, *by_field[key]) for item, key in rows]


def collect(root):
    common = root / "common/src"
    package = common / "main/java/cc/thonly" / MOD
    base = f"assets/{MOD}"
    original = common / "main/resources"
    generated = common / "generated/resources"
    songs = resources(root, "data", "jukebox_song")
    items = resources(root, "assets", "items")
    models = resources(root, "assets", "models")
    sounds = read_json(generated / base / "sounds.json")
    shared = definitions(root)["sounds"]
    assets = {"albums": {}, "models": [], "textures": [], "sounds": []}
    entries, events, keys = {}, {}, []
    for name, path, duration, output in registrations(package):
        item, song = MOD + ":" + name, MOD + ":" + path
        if not path.startswith("records/") or song in assets["albums"].values():
            raise ValueError(f"Unexpected song key {song}")
        description = f"jukebox_song.{MOD}." + path.replace("/", ".")
        if read_json(songs[song]) != {
                "description": {"translate": description}, "sound_event": {"sound_id": song},
                "length_in_seconds": duration, "comparator_output": output}:
            raise ValueError(f"Review datagen jukebox song {song}")
        keys.append(description)
        assets["albums"][item] = song
        model = f"{MOD}:item/{name}"
        if (read_json(items[item]) != {"model": {"type": "minecraft:model", "model": model}}
                or read_json(models[model]) != {"parent": "minecraft:item/generated", "textures": {"layer0": model}}):
            raise ValueError(f"Review album art {item}")
        assets["models"].append(models[model].relative_to(generated).as_posix())
        texture, audio = f"{base}/textures/item/{name}.png", f"{base}/sounds/{path}.ogg"
        for file in (texture, audio):
            if not (original / file).is_file():
                raise FileNotFoundError(file)
        assets["textures"].append(texture)
        event = sounds[path]
        subtitle = f"sound.{MOD}.{path}"
        if event != {"sounds": [{"name": song}], "subtitle": subtitle}:
            raise ValueError(f"Review album sound {song}")
        # The edible bad_apple already owns this event, subtitle and original recording.
        if song == MOD + ":records/badapple":
            if shared.get(song) != event:
                raise ValueError("Run sync_bad_apple.py first")
        else:
            events[song] = event
            keys.append(subtitle)
            assets["sounds"].append(audio)
        entries[item] = {"material": "paper", "data": {
            "item_name": "<!i><lang:item.minecraft.music_disc_5>", "jukebox_playable": song,
            "components": {"minecraft:max_stack_size": 1, "minecraft:rarity": "uncommon"}}, "model": model}
    if set(songs) != set(assets["albums"].values()):
        raise ValueError("Review missing or extra jukebox data")
    languages = resources(root, "assets", "lang")
    translated = {}
    for locale in ("en_us", "zh_cn", "zh_tw", "ja_jp"):
        rows = read_json(languages[MOD + ":" + locale])
        translated[locale] = {key: rows[key] for key in keys}
    return {"items": entries, "sounds": events}, assets, translated


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    project = args.root.resolve()
    sync_fragments(project, "albums", *collect(project), check=args.check)
