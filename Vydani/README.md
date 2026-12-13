# Vydání Archaeology

**0.6.0+26.4** (alpha) — oblíbené mody (výběr POP):
- body nalezišť v Xaero's Minimap a JourneyMap (dají se vypnout);
- úlomky v podezřelých blocích Dungeons and Taverns a Moog's End Structures;
- pyramidy a studny v pouštích Biomes O' Plenty a naleziště ve všech biomech Endu;
- netheritové ingoty Advanced Netherite na netheritový štětec;
- poutnická lucerna svítí s LambDynamicLights.

[JAR pro Fabric 26.4](meow-archaeology-0.6.0+26.4.jar) · [kontrolní součet](SHA256SUMS.txt) · [plán kompatibility](kompatibilita-plan.md) · [změny](../CHANGELOG.md)

**0.5.0+26.4** (alpha) — Jade a WTHIT (průběh čištění a artefakt u stolu, netheritový štětec u netherových a endových bloků), nastavení přes Cloth Config a Mod Menu (četnost nálezů, naleziště v Netheru a Endu, doba čištění, rychlý zlatý štětec, pravidlo netheritového štětce) a štětce z jiných modů v dílně (tag `c:tools/brush`). [JAR pro Fabric 26.4](meow-archaeology-0.5.0+26.4.jar) · [kontrolní součet](SHA256SUMS.txt) · [plán kompatibility](kompatibilita-plan.md) · [změny](../CHANGELOG.md)

**0.4.1+26.4** (alpha) — s Fletchingem ukazuje JEI u ruin stezky i sponu toulce a její šanci. [JAR pro Fabric 26.4](meow-archaeology-0.4.1+26.4.jar) · [kontrolní součet](SHA256SUMS.txt) · [změny](../CHANGELOG.md)

**0.4.0+26.4** (alpha) — volitelná podpora JEI (32.3 pro 26.4): stránky Čištění úlomků, Skládání artefaktů a Archeologické nálezy (všechna naleziště se šancí na blok), šipky v dílně otevírají JEI, tlačítko „+“ plní dílnu, info stránky štětců a netherových/endových bloků. Bez JEI se nic nemění. [JAR pro Fabric 26.4](meow-archaeology-0.4.0+26.4.jar) · [kontrolní součet](SHA256SUMS.txt) · [změny](../CHANGELOG.md)

**0.3.2+26.4** (alpha) — převod na Minecraft 26.4 (Fabric API 0.169.3+26.4), obsah stejný jako 0.3.1. [JAR pro Fabric 26.4](meow-archaeology-0.3.2+26.4.jar) · [kontrolní součet](SHA256SUMS.txt) · [změny](../CHANGELOG.md)

**0.3.1+26.3** (alpha) — vyrovnaná četnost nalezišť: podezřelý duší písek zhruba v každém čtvrtém chunku údolí duší (dřív skoro nebyl), v Endu asi o polovinu méně podezřelého endového kamene; ikona série v Mod Menu. [JAR pro Fabric 26.3](meow-archaeology-0.3.1+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [změny](../CHANGELOG.md)

**0.3.0+26.3** (alpha) — záložka achievementů „Sbírka artefaktů“ (17) a napojení na Fletching Table: prastará spona toulce jako vzácný nález v trail ruins, jen když je Fletching nainstalovaný. [JAR pro Fabric 26.3](meow-archaeology-0.3.0+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [změny](../CHANGELOG.md)

**0.2.0+26.3** (alpha) — naleziště v Netheru a Endu volně v krajině: podezřelý duší písek v Údolí duší, podezřelý štěrk v Netheru a podezřelý endový kámen na vnějších ostrovech, odkryje je jen netheritový štětec. [JAR pro Fabric 26.3](meow-archaeology-0.2.0+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [náhled bloků](../Navrhy/naleziste-bloky.png) · [změny](../CHANGELOG.md)

**0.1.1+26.3** (alpha) — vybrané textury z [2. kola](../Navrhy/textury-kolo2.html): artefakty E (animované), kusy H (malovaný střep), úlomky L (ulomený roh bloku), stůl N (přihrádky). [JAR pro Fabric 26.3](meow-archaeology-0.1.1+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [náhled textur](../Navrhy/textury-vybrane.png) · [změny](../CHANGELOG.md)

**0.1.0+26.3** (alpha) — první verze: čtyři štětce, vzácné vanilla poklady, zanesené úlomky, archeologický stůl a deset artefaktů se schopnostmi. Textury úlomků, kusů, artefaktů a stolu jsou zástupné. [JAR pro Fabric 26.3](meow-archaeology-0.1.0+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [změny](../CHANGELOG.md)

Ověřeno: 0.6.0 build a 38 serverových gametestů s D&T, Moog's, BOP, Ecologics, Advanced Netherite, Lithium, FerriteCore, C2ME a ModernFix. Klientský test běžel se všemi mody z výběru (169 modů včetně knihoven a modulů Fabric API) a ověřil:
- bod na minimapě Xaero a v JourneyMap po ometení pyramidového písku (dva bloky = jeden bod);
- světlo 15 u lucerny v LambDynamicLights;
- otevření dílny s Controlify, Sodium a Iris.

Ovladačem samotným ani ve hře zatím netestováno. 0.5.0 build, 33 serverových gametestů a klientský test s JEI, Jade, WTHIT a Mod Menu (obrazovka nastavení, popisky stolu a podezřelého endového kamene); dřívější verze build, 26 serverových gametestů a klientský test ve skutečném světě (0.3.1 i 0.3.2 na 26.4; 0.4.0 s JEI 32.3.0.7 včetně testu JEI stránek, šipky v dílně a tlačítka „+“; 0.4.1 i se všemi pěti Meow mody a JEI z instance najednou); 0.3.0 build a 16 serverových gametestů, jednou i s nainstalovaným Fletchingem 1.12.0-preview.2 (spona padá v ~1,5 % / ~0,6 %). Ve hře zatím netestováno.

## Modrinth

Vydání 0.1.0 pro Minecraft 26.3 na Fabricu bylo 5. prosince 2026 nahráno přes API (token z uživatelské proměnné prostředí `MODRINTH_API_KEY`) a odesláno ke schválení s licencí All Rights Reserved a viditelností Unlisted. Soubor stažený z CDN bez přihlášení odpovídá místnímu SHA-256.

- [Projekt](https://modrinth.com/mod/meow-enhancements-archaeology) — id `mgFaWoDE`, kategorie Adventure (+ Equipment, Game Mechanics), prostředí klient i server
- [Verze 0.1.0+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.1.0+26.3) — id `cknlayIT`, Alpha, Fabric API required
- [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/cknlayIT/meow-archaeology-0.1.0%2B26.3.jar)
- [Verze 0.1.1+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.1.1+26.3) — id `gsiOGFmq`, Alpha, nahráno 5. 12. 2026, prostředí nastavené rovnou při vytvoření (`environment` v datech verze). CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/gsiOGFmq/meow-archaeology-0.1.1%2B26.3.jar)
- [Verze 0.2.0+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.2.0+26.3) — id `2T6jYPWp`, Alpha, nahráno 5. 12. 2026 i s aktualizovaným popisem projektu. CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/2T6jYPWp/meow-archaeology-0.2.0%2B26.3.jar)
- [Verze 0.3.0+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.3.0+26.3) — id `31iItqBs`, Alpha, Fletching Table jako volitelná závislost, nahráno 5. 12. 2026. CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/31iItqBs/meow-archaeology-0.3.0%2B26.3.jar)
- [Verze 0.3.1+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.3.1+26.3) — id `OgkLkNPY`, Alpha, nahráno 5. 12. 2026. CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/OgkLkNPY/meow-archaeology-0.3.1%2B26.3.jar)
- [Verze 0.3.2+26.4](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.3.2+26.4) — id `J6jZyzKQ`, Alpha, Minecraft 26.4, nahráno 12. 12. 2026. CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/J6jZyzKQ/meow-archaeology-0.3.2%2B26.4.jar)
- [Verze 0.4.0+26.4](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.4.0+26.4) — id `VFshk4zo`, Alpha, JEI jako volitelná závislost, nahráno 13. 12. 2026. CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/VFshk4zo/meow-archaeology-0.4.0%2B26.4.jar)
- [Verze 0.4.1+26.4](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.4.1+26.4) — id `NfcoJ7Y7`, Alpha, nahráno 13. 12. 2026. CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/NfcoJ7Y7/meow-archaeology-0.4.1%2B26.4.jar)
- Popis: [Modrinth/Description.md](Modrinth/Description.md), ikona: [Modrinth/icon.png](Modrinth/icon.png). Galerie: 9 obrázků (5. 12. 2026, výběr z [3. kola](../Navrhy/kolo3.html): v galerii styl „jako ve hře“, v popisu katalog), zdroje v [Modrinth/galerie](Modrinth/galerie), generátor `tools/art/gallery.py`. Obrázek záložky achievementů přibyl s 0.3.0.

Poznámka k API: `client_side`/`server_side` v API v2 už nestačí. Prostředí se nastavuje u verze přes `PATCH /v3/version/{id}` s `{"environment":"client_and_server"}`, jinak odeslání ke schválení (`status: processing`) skončí chybou `select_environment`.
