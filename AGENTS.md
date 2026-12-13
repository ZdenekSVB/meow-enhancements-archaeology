# Meow Enhancements — Archaeology

Víc možností u archeologie: víc zajímavých nálezů ve štětcování (vzácné věci jako totem nesmrtelnosti, vlastní artefakty, relikvie) a víc důvodů archeologii dělat.

## Standard Meow Enhancements

Společná pravidla celé série jsou v repu standardu: `../Meow Enhancements - Standard/README.md` (GitHub `ZdenekSVB/meow-enhancements-standard`). Patří sem priority, technický základ, hratelnost, stavba GUI, texty, návrhy, testy, vydávání a git. Vzorem je Fletching Table. Tento soubor obsahuje jen pravidla navíc pro tento mod. Když se se standardem rozchází, platí standard, pokud tu výjimka není výslovně uvedená. Nové obecné pravidlo patří do standardu, ne sem.

## Kompatibilita s ostatními Meow mody (vždy dodržet)

Všechny mody ve složce `Meow Enhancements` musí jít nainstalovat a hrát spolu v jedné instanci.

- **Stejné verze** jako ostatní mody: Minecraft `26.4`, Fabric Loader `0.20.1`, Fabric API `0.169.3+26.4`, Java 25, Loom `1.20.2`, Gradle wrapper `9.9.4`. Když se zvedá verze, zvedá se ve všech modech najednou.
- **Vlastní jmenný prostor**: mod id `meow_archaeology`, balíček `dev.meow.archaeology`, všechny registry, data, textury, lang klíče, mixiny a síťové payloady pod `meow_archaeology`. Nikdy nepřepisovat vanilla soubory (`assets/minecraft/...`, `data/minecraft/...`), pokud to nejde jinak.
- **Žádný mod nevyžaduje jiný Meow mod.** Spolupráce jen volitelně (`suggests` ve `fabric.mod.json`, kontrola `FabricLoader.isModLoaded`).
- **Mixiny šetrně**: raději `@Inject`/`@ModifyReturnValue` než `@Overwrite`/`@Redirect`, aby se nepraly s jinými mody (ani cizími).
- **Data bloků a předmětů** přes Fabric Data Attachment API / data komponenty, ne přes vlastní NBT hacky — přežijí odinstalaci modu bez rozbití světa.

## Dokumentace funkcí

`Dokumentace/funkce.md` (Standard 3.8): co mod umí, jak se chová s jinými mody a s ostatními Meow mody. Před změnou funkce si přečti její bod. Mění se ve stejném commitu jako kód.

## Kompatibilita s cizími mody

Plán a stav jsou ve `Vydani/kompatibilita-plan.md`, pravidla ve Standardu 3.7.
- JEI je v `client/jei`, Jade a WTHIT v `compat/` (serverová data a řádky) a `client/compat/JadeClientPlugin`.
- Obsah archeologického stolu klient nezná, proto ho posílá server přes data provider Jade nebo WTHIT (Standard 3.7, odkud berou Jade a WTHIT data).
- Dílna a další místa, kde se štětec přijímá, ho poznávají podle tagu `meow_archaeology:brushes`, ne podle třídy. Tag obsahuje i `#c:tools/brush`.
- Mapy (Xaero, JourneyMap) jsou v `client/compat/MapMarkers`. Server posílá payload `site_found` ze `site/SiteMarkers`. Druh naleziště se bere z mapy tabulek v `SiteMarkers`: každá nová tabulka v `loot_table/archaeology` tam musí přibýt, hlídá to test `PopularModsGameTest`.
- Tabulky cizích staveb mají cestu `archaeology/<namespace>/<cesta>`. Dungeons and Taverns píše složku `archaelogy/` s překlepem a `ArchaeologyLoot` ji bere taky.
- Výjimka z pravidla o vanilla souborech: `data/minecraft/tags/worldgen/biome/has_structure/desert_pyramid.json` (`replace: false`, jen přidává `#c:is_desert`). Jinak se pyramida do modových pouští dostat nedá.
- Testy běží s oblíbenými mody z Modrinth mavenu (`popularMods` v `build.gradle`). Klientské mody se ze serverového testu vyřazují přes `clientOnlyMods`. Formations je mimo, protože na 26.4 padá.

## Archeologické loot tabulky

- Vanilla tabulky `minecraft:archaeology/*` se **nepřepisují**. Mod má vlastní tabulky `data/meow_archaeology/loot_table/archaeology/<stejná cesta>.json`; mixin (`BrushableBlockEntityMixin`, `@WrapOperation` na `getRandomItems`) je hodí hned po vanilla tabulce se stejnými parametry (štěstí, štětec). Když dají předmět, nahradí vanilla nález; jinak (položka `minecraft:empty`) zůstane původní. Přídavky jiných modů a datapacků do vanilla tabulek tak zůstanou.
- Jeden štětec = jeden předmět (stack): `BrushableBlockEntity` bere jen první předmět. Ve vlastních tabulkách vždy jeden pool s jedním hodem.
- `quality` u vzácných položek + záporná `quality` u `minecraft:empty` = smaragdový štětec (atribut Štěstí v hlavní ruce) najde víc.
- Předměty jiných Meow modů (např. `meow_fletching:ancient_quiver_clasp`) jen když je mod načtený.

## Testování

Uživatel během práce pracuje na počítači dál — build a testy jen přes Gradle na pozadí, ve hře testuje uživatel sám.

Na tomto PC není JDK v PATH; Gradle spouštěj s `JAVA_HOME` na JBR z IntelliJ (`%LOCALAPPDATA%\Programs\IntelliJ IDEA 2026.1\jbr`, Java 25).

## Verzování

- GitHub: veřejné repo [ZdenekSVB/meow-enhancements-archaeology](https://github.com/ZdenekSVB/meow-enhancements-archaeology), větev `main`.
- Push s tokenem z uživatelské proměnné `PERSONAL_GITHUB_TOKEN` (hodnotu nikdy nevypisovat ani neukládat do URL remote ani do configu): `GH_TOKEN` pro `gh`, pro push `git -c credential.helper= -c "credential.helper=!gh auth git-credential" push`.
- Commity `typ(oblast): co a proč` s lokální identitou repa (ZdenekSVB + GitHub noreply e-mail), nikdy force push.
