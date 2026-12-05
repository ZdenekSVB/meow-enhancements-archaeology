# Vydání Archaeology

**0.2.0+26.3** (alpha) — naleziště v Netheru a Endu volně v krajině: podezřelý duší písek v Údolí duší, podezřelý štěrk v Netheru a podezřelý endový kámen na vnějších ostrovech, odkryje je jen netheritový štětec. [JAR pro Fabric 26.3](meow-archaeology-0.2.0+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [náhled bloků](../Navrhy/naleziste-bloky.png) · [změny](../CHANGELOG.md)

**0.1.1+26.3** (alpha) — vybrané textury z [2. kola](../Navrhy/textury-kolo2.html): artefakty E (animované), kusy H (malovaný střep), úlomky L (ulomený roh bloku), stůl N (přihrádky). [JAR pro Fabric 26.3](meow-archaeology-0.1.1+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [náhled textur](../Navrhy/textury-vybrane.png) · [změny](../CHANGELOG.md)

**0.1.0+26.3** (alpha) — první verze: čtyři štětce, vzácné vanilla poklady, zanesené úlomky, archeologický stůl a deset artefaktů se schopnostmi. Textury úlomků, kusů, artefaktů a stolu jsou zástupné. [JAR pro Fabric 26.3](meow-archaeology-0.1.0+26.3.jar) · [kontrolní součet](SHA256SUMS.txt) · [změny](../CHANGELOG.md)

Ověřeno: build a 14 serverových gametestů (0.2.0). Ve hře zatím netestováno.

## Modrinth

Vydání 0.1.0 pro Minecraft 26.3 na Fabricu bylo 5. prosince 2026 nahráno přes API (token z uživatelské proměnné prostředí `MODRINTH_API_KEY`) a odesláno ke schválení s licencí All Rights Reserved a viditelností Unlisted. Soubor stažený z CDN bez přihlášení odpovídá místnímu SHA-256.

- [Projekt](https://modrinth.com/mod/meow-enhancements-archaeology) — id `mgFaWoDE`, kategorie Adventure (+ Equipment, Game Mechanics), prostředí klient i server
- [Verze 0.1.0+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.1.0+26.3) — id `cknlayIT`, Alpha, Fabric API required
- [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/cknlayIT/meow-archaeology-0.1.0%2B26.3.jar)
- [Verze 0.1.1+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.1.1+26.3) — id `gsiOGFmq`, Alpha, nahráno 5. 12. 2026, prostředí nastavené rovnou při vytvoření (`environment` v datech verze). CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/gsiOGFmq/meow-archaeology-0.1.1%2B26.3.jar)
- [Verze 0.2.0+26.3](https://modrinth.com/mod/meow-enhancements-archaeology/version/0.2.0+26.3) — id `2T6jYPWp`, Alpha, nahráno 5. 12. 2026 i s aktualizovaným popisem projektu. CDN soubor odpovídá místnímu SHA-256. [Stáhnout JAR](https://cdn.modrinth.com/data/mgFaWoDE/versions/2T6jYPWp/meow-archaeology-0.2.0%2B26.3.jar)
- Popis: [Modrinth/Description.md](Modrinth/Description.md), ikona: [Modrinth/icon.png](Modrinth/icon.png). Galerie: 8 obrázků (5. 12. 2026, výběr z [3. kola](../Navrhy/kolo3.html): v galerii styl „jako ve hře“, v popisu katalog), zdroje v [Modrinth/galerie](Modrinth/galerie), generátor `tools/art/gallery.py`. Obrázek záložky achievementů (`hra-3-achievementy.png`) se nahraje až s verzí, která achievementy obsahuje.

Poznámka k API: `client_side`/`server_side` v API v2 už nestačí. Prostředí se nastavuje u verze přes `PATCH /v3/version/{id}` s `{"environment":"client_and_server"}`, jinak odeslání ke schválení (`status: processing`) skončí chybou `select_environment`.
