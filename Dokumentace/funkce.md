# Funkce Archaeology

Stav k verzi **0.6.0+26.4**. Pravidla dokumentu jsou ve Standardu, bod 3.8: mění se ve stejném commitu jako kód a před změnou funkce se přečte její bod.

Cesty ke kódu jsou od `src/main/java/dev/meow/archaeology/` (klient `src/client/java/…`). Testy jsou v `src/gametest/java/dev/meow/archaeology/`.

## 1. Funkce bez dalších modů

- **Štětce.** Zlatý, diamantový a smaragdový štětec se vyrábí jako vanilla štětec (pírko, materiál, hůlka). Netheritový štětec vznikne v kovářském stole z diamantového a netheritového ingotu.
  - Zlatý: ometá dvakrát rychleji, výdrž 24.
  - Diamantový: výdrž 512.
  - Smaragdový: výdrž 128 a v ruce dává +3 Štěstí, takže vzácné nálezy padají častěji.
  - Netheritový: výdrž 1024, nehoří a jako jediný odkryje naleziště v Netheru a Endu.
  - Opravují se svým materiálem. Fungují v dávkovači a umí ometat štítky z pásovců jako vanilla štětec.
  - Nastavení: Rychlý zlatý štětec (zapnuto).
  - Kód: `BrushTier`, `ArchaeologyBrushItem`, `MeowArchaeology` (pásovec, dávkovač). Test: `ArchaeologyGameTest.goldenBrushUncoversInHalfTheTime`, `CompatGameTest.settingsChangeCleaningAndBrushSpeed`. Dávkovač a pásovec test nemají.
- **Vzácné poklady na vanilla nalezištích.** Pouštní pyramida a studna, oceánské ruiny a ruiny stezky dávají vedle vanilla nálezů i vzácné věci a zanesené úlomky:
  - pyramida: Totem nesmrtelnosti 1,5 %, očarované zlaté jablko 0,4 %, úlomek 15 %;
  - studna: totem 1 %, úlomek 12 %;
  - oceánské ruiny: Srdce moře 1,2 %, trojzubec 1,2 %, úlomek 15 %;
  - ruiny stezky: totem 1–2 %, desky, diamant, úlomek 11 % (běžné) a 18 % (vzácné).
  - Vanilla tabulky se nepřepisují. Vlastní tabulka `meow_archaeology:archaeology/<cesta>` se hodí hned po vanilla a když dá předmět, nahradí vanilla nález.
  - Nastavení: Četnost nových nálezů (0–300 %, výchozí 100).
  - Kód: `ArchaeologyLoot`, `mixin/BrushableBlockEntityMixin`. Test: `ArchaeologyGameTest.extraFindTablesLoadForEveryVanillaSite`, `ArchaeologyGameTest.desertPyramidSometimesGivesExtraFinds`, `CompatGameTest.findsChanceScalesRolls`.
- **Naleziště v Netheru a Endu.** Volně v krajině, ne ve stavbách:
  - Podezřelý duší písek v údolí duší písku;
  - podezřelý štěrk na štěrku v Netheru;
  - Podezřelý endový kámen na vnějších ostrovech Endu.
  - Odkryje je jen Netheritový štětec. Dávají netherové nebo endové úlomky a nálezy jako netheritový šrot, desku Pigstep, lebku wither skeletona, schránku shulkera, dračí dech nebo dračí hlavu. Vanilla podezřelý štěrk jinde dál bere každý štětec.
  - Nastavení: Naleziště v Netheru a Endu (0–300 %, výchozí 100, jen nová krajina) a Nether a End jen netheritovým štětcem (zapnuto).
  - Kód: `site/OtherworldSites`, `site/SuspiciousPatchFeature`, `mixin/BrushableBlockEntityMixin`. Test: `OtherworldSitesGameTest.*`, `CompatGameTest.otherworldlyBrushCanBeTurnedOff`, `ArchaeologyClientTest` (netherSites, endSites).
- **Zanesené úlomky.** Pouštní, mořský, stezkový, netherový a endový zanesený úlomek. Při ometání někdy padne 1–4 kusy místo běžného nálezu.
  - Kód: `artifact/EncrustedFragmentItem`. Test: `ArtifactGameTest.fragmentsTagHoldsEverySite`.
- **Dílna archeologa.** Vyrábí se z papíru, štětce a prken. Úlomek se v ní čistí libovolným štětcem: štětec se opotřebuje a z úlomku je náhodný kus artefaktu z jeho naleziště.
  - Nastavení: Čištění úlomku (1–10 s, výchozí 2).
  - Kód: `workshop/ArchaeologistTableBlock`, `ArchaeologistTableBlockEntity`, `ArchaeologistTableMenu`, klient `ArchaeologistTableScreen`. Test: `ArtifactGameTest.tableCleansFragmentIntoPieceOfItsSite`, `ArchaeologyClientTest` (table).
- **Skládání artefaktů.** V mřížce 3×3 dílny: slabý artefakt ze 4 kusů, silný z 9. Chybějící kusy se ukazují jako vybledlé obrysy.
  - Kód: `workshop/ArtifactAssembly`. Test: `ArtifactGameTest.weakArtifactNeedsFourPiecesAndConsumesThem`, `ArtifactGameTest.strongArtifactNeedsNinePieces`.
- **Artefakty.** Pravé tlačítko spustí schopnost, pak se artefakt nabíjí. Doma (v biomu svého naleziště, mořské i ve vodě) se nabíjí dvakrát rychleji.
  - Skarabeův amulet (25 s): skok vpřed, bez pádového zranění.
  - Sluneční disk (90 s): pálí nemrtvé kolem a léčí.
  - Mušle přílivu (20 s): vlna odhodí moby.
  - Koruna utopenců (120 s): dva utopenci bojují 30 s za hráče.
  - Poutníkova lucerna (30 s): zvýrazní tvory v okolí.
  - Kronika předků (120 s): přenese na místo oživení.
  - Kost uschlého (20 s): vystřelí lebku withera.
  - Pekelné srdce (90 s): kruh ohně a odolnost proti ohni.
  - Shulkerova perla (25 s): vznese moby před hráčem.
  - Oko prázdnoty (60 s): teleport tam, kam hráč kouká.
  - Kód: `artifact/Artifact`, `ArtifactItem`, `ArtifactAbilities`, `ArtifactAllies`, `ArtifactSite` (domov). Test: `GameplayGameTest.*`, `ArtifactGameTest.drownedCrownSummonsTwoAllies`, `ArtifactGameTest.tideShellPushesMobsAway`, `GameplayGameTest.cooldownIsHalvedAtHome`.
- **Achievementy.** Záložka Sbírka artefaktů: pro každé naleziště větev úlomek, slabý a silný artefakt (Písky času, Potopená tajemství, Po staré stezce, Popel minulosti, Ozvěny prázdnoty) a výzva Kurátor za všech deset artefaktů.
  - Data: `data/meow_archaeology/advancement/collection/`. Test: `ArchaeologyGameTest.relicCollectionTabLoads`, `GameplayGameTest.advancementsAreGrantedByItems`, `ArchaeologyClientTest` (advancements).
- **Kreativní záložka** Archeologie se všemi předměty. Kód: `ArchaeologyContent`. Test: `ArchaeologyClientTest` (creativeTab).
- **Nastavení.** Soubor `config/meow-archaeology.json`. Obrazovka z Mod Menu nebo tlačítkem „Archeologie…“ v Možnostech.
  - Hratelnost: hodnoty u funkcí výše. Platí ve vlastním světě a v LAN, na serveru platí nastavení serveru (payload `gameplay_settings`).
  - Tento počítač: Naleziště na mapě (viz mapy v části 2).
  - Kód: `ArchaeologyConfig`, klient `ArchaeologyConfigScreen`, `ArchaeologySettings`, `ArchaeologyModMenu`. Test: `CompatGameTest.settingsSurviveTheNetwork`, `CompatClientTest` (settings).

## 2. S dalšími mody

Všechno volitelné (`suggests`). Bez cizího modu se nic nemění.

| Mod (id) | Co se změní | Napojení | Kód | Test | Od |
|---|---|---|---|---|---|
| JEI (`jei`) | Stránky Čištění úlomků, Skládání artefaktů a Archeologické nálezy (každé naleziště s blokem, štětci a šancí nálezů). Šipky v dílně je otevírají, „+“ přesune úlomky, štětce a kusy do dílny. Info stránky štětců, dílny a podezřelých bloků. | entrypoint `jei_mod_plugin` | `client/jei/*` | `JeiClientTest` | 0.4.0 |
| Jade (`jade`), WTHIT (`wthit`) | U dílny průběh čištění a skládaný nebo hotový artefakt. U podezřelých bloků, které potřebují netheritový štětec, řádek „Odkryje jen netheritový štětec“. Obojí posílá server. | entrypoint `jade`, `waila_plugins.json` + data provider | `compat/JadePlugin`, `compat/WthitPlugin`, `compat/TableTooltip`, `compat/SuspiciousTooltip`, `client/compat/JadeClientPlugin` | `CompatGameTest.tableTooltipShowsCleaningAndAssembly`, `CompatClientTest` (jade-wthit) | 0.5.0 (řádek ze serveru 0.6.0) |
| Cloth Config (`cloth-config`), Mod Menu (`modmenu`) | Obrazovka nastavení. Cloth Config je přibalený. | JiJ, entrypoint `modmenu` | `client/ArchaeologyConfigScreen`, `client/ArchaeologyModMenu` | `CompatClientTest` (settings) | 0.5.0 |
| Štětce jiných modů | Dílna je bere. Naše štětce jsou v `c:tools/brush`. | tag `c:tools/brush` v `meow_archaeology:brushes` | `ArchaeologyTags` | `CompatGameTest.brushesShareTheConventionTag`, `CompatGameTest.tableCleansWithBrushOfAnotherMod` | 0.5.0 |
| Xaero's Minimap (`xaerominimap`), World Map (`xaeroworldmap`) | Když hráč začne ometat blok naleziště, přibude bod s druhem a barvou naleziště. Bloky jedné stavby dají jeden bod. Xaero nemá veřejné API, používají se jeho vnitřní třídy; při chybě se bod jen nepřidá. | payload `site_found` ze serveru | `site/SiteMarkers`, `client/compat/MapMarkers`, `XaeroWaypoints` | `CompatClientTest` (map-point) | 0.6.0 |
| JourneyMap (`journeymap`) | Stejný bod jako u Xaero. | API v2, entrypoint `journeymap` | `client/compat/JourneyMapWaypoints` | `CompatClientTest` (map-point) | 0.6.0 |
| Dungeons and Taverns (`mr_dungeons_andtaverns`) | Úlomky v jeho podezřelých blocích: ruiny, džunglové ruiny, krypta, toxické doupě, jeskynní komnata, osamělý strom, ruiny s kondutem, pouštní ruiny. D&T píše složku `archaelogy/` s překlepem. | data `loot_table/archaeology/nova_structures/*`, `ruins`, `jungle_ruins` | `ArchaeologyLoot` | `ArchaeologyGameTest.extraFindTablesForStructureMods`, `PopularModsGameTest.structureModTablesAreReal` | 0.6.0 |
| Moog's End Structures (`mes`) | Endové úlomky v jeho podezřelém písku, bez netheritového štětce. | data `loot_table/archaeology/mes/end_sand` | `ArchaeologyLoot` | `ArchaeologyGameTest.extraFindTablesForStructureMods` | 0.6.0 |
| Biomes O' Plenty (`biomesoplenty`) | Pouštní pyramidy a studny i v jeho pouštích. Naleziště Endu ve všech biomech Endu kromě středního ostrova. | tag `c:is_desert`, `#minecraft:is_end`, `data/minecraft/tags/worldgen/biome/has_structure/desert_pyramid.json` | `site/ModdedBiomeSites`, `site/OtherworldSites` | `PopularModsGameTest.moddedBiomesGetDigSites` | 0.6.0 |
| Advanced Netherite (`advancednetherite`) | Jeho čtyři netheritové ingoty udělají a opraví netheritový štětec. | tag `meow_archaeology:netherite_brush_materials` | `ArchaeologyTags` | `CompatGameTest.advancedNetheriteIngotsMakeNetheriteBrushes` | 0.6.0 |
| LambDynamicLights (`lambdynlights`) | Poutníkova lucerna v ruce svítí (15). | data `assets/meow_archaeology/dynamiclights/item/pilgrim_lantern.json` | — | `CompatClientTest` (LightCatcher) | 0.6.0 |
| Controlify (`controlify`) | Dílna se ovládá ovladačem. Vlastní kód není potřeba (běžná obrazovka se sloty). Ovladačem netestováno. | — | — | `CompatClientTest` (table-controlify) | 0.6.0 |
| Sodium, Iris, Sodium Extra, Entity Culling, ImmediatelyFast, FerriteCore, Lithium, MoreCulling, C2ME, ModernFix, Particle Core | Nic se nemění, jen testováno spolu. | — | — | `CompatClientTest`, serverové testy | 0.6.0 |
| Moog's Voyager a Soaring Structures, Villages and Pillages, Towers of the Wild | Úmyslně nic: nemají podezřelé bloky s tabulkou. | — | — | — | 0.6.0 |
| Ecologics (`ecologics`) | Úmyslně nic: nemá vlastní biomy. Pozor: padá vedle Farmer's Delight. | — | — | — | 0.6.0 |
| Formations (`formations`) a doplňky Nether, Overworld | **Nefunguje na 26.4.** Jádro ve vývojovém běhu nenačte svět (příkaz neprojde Fabric Command API) a potřebuje SuperMartijn642's Core Lib, který neuvádí. Nether a Overworld jsou buildy pro 1.21 a padají při startu. V testech nejsou. Podezřelé bloky nemají. | — | — | — | 0.6.0 |

## 3. S ostatními Meow mody

| Mod | Co se stane | Napojení | Kód | Test | Od |
|---|---|---|---|---|---|
| Fletching Table (`meow_fletching`) | Na ruinách stezky se dá vykopat Prastará spona toulce (asi 0,6 % z běžného a 1,5 % ze vzácného podezřelého štěrku). JEI ji ukazuje na stránce nálezů. | `isModLoaded` + úprava naší tabulky | `compat/FletchingCompat`, `client/jei/SiteFinds` | `ArchaeologyGameTest.fletchingClaspJoinsTrailFindsOnlyWhenInjected`, `JeiClientTest` | 0.3.0 (JEI 0.4.1) |
| Alchemy, Animal Genetics, Mob Variants | Nic zvláštního. Hrají spolu v jedné instanci (vlastní jmenné prostory). | — | — | testovací instance `meow-kompatibilita` | — |

## 4. Možná později

Plán dalších modů (EMI, REI, Accessories, Patchouli, YUNG's, naleziště D&T v JEI…) je ve [`Vydani/kompatibilita-plan.md`](../Vydani/kompatibilita-plan.md), část „Možná později“.
