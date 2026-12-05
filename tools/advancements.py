"""Writes the "Relic Collection" advancement tab (choice C of Navrhy/kolo3.html) and its en/cs lang keys.

Usage: python tools/advancements.py <src/main/resources>
Tab: the Archaeologist's Table as root, one branch per dig site (fragment -> weak -> strong artifact)
and the challenge "Curator" for all ten artifacts.
"""
import json
import os
import sys

NS = "meow_archaeology"
SITES = [  # site, weak, strong, english branch title, czech branch title
    ("desert", "scarab_amulet", "sun_disk", "Sands of Time", "Písky času"),
    ("ocean", "tide_shell", "drowned_crown", "Sunken Secrets", "Potopená tajemství"),
    ("trail", "pilgrim_lantern", "ancestor_chronicle", "Down the Old Trail", "Po staré stezce"),
    ("nether", "withered_bone", "nether_heart", "Ashes of the Past", "Popel minulosti"),
    ("end", "shulker_pearl", "void_eye", "Echoes of the Void", "Ozvěny prázdnoty"),
]
SITE_CS = {"desert": "pouště", "ocean": "oceánu", "trail": "stezky", "nether": "Netheru", "end": "Endu"}
SITE_EN = {"desert": "Desert", "ocean": "Ocean", "trail": "Trail", "nether": "Nether", "end": "End"}


def has(item):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"{NS}:{item}"}]}}


def adv(path, parent, icon, frame, criteria, **extra):
    key = f"advancements.{NS}.collection.{path}"
    display = {"icon": {"id": icon}, "title": {"translate": f"{key}.title"},
               "description": {"translate": f"{key}.description"}, "frame": frame}
    if parent is None:
        display.update(background="minecraft:block/suspicious_sand_0", show_toast=False, announce_to_chat=False)
    out = {}
    if parent:
        out["parent"] = f"{NS}:collection/{parent}"
    out.update(display=display, criteria=criteria)
    out.update(extra)
    return path, out


def main(res):
    items = []
    items.append(adv("root", None, f"{NS}:archaeologist_table", "task", {"has_table": has("archaeologist_table")}))
    en = {"root": ("Relic Collection", "Get an Archaeologist's Table")}
    cs = {"root": ("Sbírka artefaktů", "Získej dílnu archeologa")}
    for site, weak, strong, title_en, title_cs in SITES:
        items.append(adv(f"{site}_fragment", "root", f"{NS}:{site}_encrusted_fragment", "task",
                         {"has_fragment": has(f"{site}_encrusted_fragment")}))
        for path, parent, item, frame in ((f"{site}_weak", f"{site}_fragment", weak, "task"),
                                          (f"{site}_strong", f"{site}_weak", strong, "goal")):
            entry = adv(path, parent, f"{NS}:{item}", frame, {"has_artifact": has(item)})
            entry[1]["display"]["title"] = {"translate": f"item.{NS}.{item}"}  # titled by the artifact itself
            items.append(entry)
        en[f"{site}_fragment"] = (title_en, f"Brush up an encrusted fragment: {SITE_EN[site]}")
        cs[f"{site}_fragment"] = (title_cs, f"Vykopej zanesený úlomek z {SITE_CS[site]}")
        en[f"{site}_weak"] = (None, "Assemble this weak artifact from 4 pieces")
        cs[f"{site}_weak"] = (None, "Slož tento slabý artefakt ze 4 kusů")
        en[f"{site}_strong"] = (None, "Assemble this strong artifact from 9 pieces")
        cs[f"{site}_strong"] = (None, "Slož tento silný artefakt z 9 kusů")
    every = {}
    for site, weak, strong, *_ in SITES:
        every[weak] = has(weak)
        every[strong] = has(strong)
    items.append(adv("curator", "trail_strong", f"{NS}:void_eye", "challenge", every, rewards={"experience": 200}))
    en["curator"] = ("Curator", "Assemble all ten artifacts")
    cs["curator"] = ("Kurátor", "Slož všech deset artefaktů")

    for path, data in items:
        p = f"{res}/data/{NS}/advancement/collection/{path}.json"
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2, ensure_ascii=False)
            f.write("\n")

    for lang, table in (("en_us", en), ("cs_cz", cs)):
        p = f"{res}/assets/{NS}/lang/{lang}.json"
        d = json.load(open(p, encoding="utf-8"))
        d = {k: v for k, v in d.items() if not k.startswith(f"advancements.{NS}.collection.")}
        for path, (title, desc) in table.items():
            if title:
                d[f"advancements.{NS}.collection.{path}.title"] = title
            d[f"advancements.{NS}.collection.{path}.description"] = desc
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(len(items), "advancements")


if __name__ == "__main__":
    main(sys.argv[1])
