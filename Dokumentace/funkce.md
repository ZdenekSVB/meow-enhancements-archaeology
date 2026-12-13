# Archaeology – funkce a chování

Dokument podle bodu 3.8 Standardu série popisuje celkový stav modu (Minecraft 26.4, verze 0.6.0) a mění se ve stejném commitu jako kód. Třídy jsou v `dev.meow.archaeology`, testy v `src/gametest`.

## Funkce bez dalších modů

### Štětce

- **Zlatý, diamantový, smaragdový štětec:** vyrábí se jako vanilla štětec (pírko, materiál, hůlka). Zlatý ometá dvakrát rychleji a má výdrž 24, diamantový výdrž 512, smaragdový výdrž 128 a v ruce +3 Štěstí, takže vzácné nálezy padají častěji. (`BrushTier`, `ArchaeologyBrushItem`, testy `ArchaeologyGameTest.goldenBrushUncoversInHalfTheTime`, `CompatGameTest.settingsChangeCleaningAndBrushSpeed`)
- **Netheritový štětec:** kovářský stůl, diamantový štětec + netheritový ingot (tag `meow_archaeology:netherite_brush_materials`). Výdrž 1024, nehoří a jako jediný odkryje naleziště v Netheru a Endu. (`BrushTier`, recept `netherite_brush_smithing`, test `OtherworldSitesGameTest.onlyNetheriteBrushUncoversOtherworldlyFinds`)
- **Oprava:** každý štětec svým materiálem. (`BrushTier`, bez testu)
- **Dávkovač a pásovec:** štětce fungují v dávkovači a ometají štítky z pásovců jako vanilla štětec. (`MeowArchaeology`, bez testu)
- **Tag:** všechny štětce jsou v `meow_archaeology:brushes` a `c:tools/brush`. (`ArchaeologyTags`, test `CompatGameTest.brushesShareTheConventionTag`)

### Vzácné poklady na vanilla nalezištích

- **Nové nálezy:** pouštní pyramida a studna, oceánské ruiny a ruiny stezky dávají vedle vanilla nálezů i vzácné věci a zanesené úlomky. (`ArchaeologyLoot`, `BrushableBlockEntityMixin`, testy `ArchaeologyGameTest.extraFindTablesLoadForEveryVanillaSite`, `ArchaeologyGameTest.desertPyramidSometimesGivesExtraFinds`)
- **Šance na blok:** pyramida Totem nesmrtelnosti 1,5 %, očarované zlaté jablko 0,4 %, úlomek 15 %; studna totem 1 %, úlomek 12 %; oceánské ruiny Srdce moře 1,2 %, trojzubec 1,2 %, úlomek 15 %; ruiny stezky totem 1 % / 2 %, úlomek 11 % (běžný štěrk) / 18 % (vzácný). (data `loot_table/archaeology/*`, test `ArchaeologyGameTest.extraFindTablesLoadForEveryVanillaSite`)
- **Vanilla tabulky zůstávají:** vlastní tabulka `meow_archaeology:archaeology/<cesta>` se hodí hned po vanilla se stejným štěstím a štětcem. Když dá předmět, nahradí vanilla nález; přídavky jiných modů do vanilla tabulek tak zůstanou. (`BrushableBlockEntityMixin`, test `ArchaeologyGameTest.desertPyramidSometimesGivesExtraFinds`)

### Naleziště v Netheru a Endu

- **Tři naleziště v krajině:** Podezřelý duší písek v údolí duší písku, podezřelý štěrk na štěrku v Netheru, Podezřelý endový kámen na vnějších ostrovech Endu (ve všech biomech `#minecraft:is_end` kromě středního ostrova). (`OtherworldSites`, `SuspiciousPatchFeature`, testy `OtherworldSitesGameTest.siteLootTablesAndWorldgenLoad`, `OtherworldSitesGameTest.patchFeaturePlacesOnExposedSoulSand`, `PopularModsGameTest.moddedBiomesGetDigSites`)
- **Jen netheritový štětec:** jiný štětec je neodkryje. Vanilla podezřelý štěrk jinde dál bere každý štětec. (`BrushableBlockEntityMixin`, `OtherworldlyBrushable`, testy `OtherworldSitesGameTest.onlyNetheriteBrushUncoversOtherworldlyFinds`, `OtherworldSitesGameTest.vanillaSuspiciousGravelStillTakesAnyBrush`)
- **Nálezy:** netherové nebo endové úlomky (33–39 %), netheritový šrot, deska Pigstep, lebka wither skeletona, schránka shulkera, dračí dech, dračí hlava a další. (data `loot_table/archaeology/nether/*`, `end/outer_islands`, test `OtherworldSitesGameTest.siteLootTablesAndWorldgenLoad`)

### Úlomky, dílna a artefakty

- **Zanesené úlomky:** Pouštní, Mořský, Stezkový, Netherový a Endový zanesený úlomek; padá 1–4 kusy místo běžného nálezu. (`EncrustedFragmentItem`, test `ArtifactGameTest.fragmentsTagHoldsEverySite`)
- **Dílna archeologa:** recept papír, štětec, papír nad 3 prkny a 2 prkny jako nohy. Úlomek se čistí libovolným štětcem z `meow_archaeology:brushes`, štětec se opotřebuje a z úlomku je náhodný kus artefaktu jeho naleziště. (`ArchaeologistTableBlock`, `ArchaeologistTableBlockEntity`, `ArchaeologistTableMenu`, `ArchaeologistTableScreen`, testy `ArtifactGameTest.tableCleansFragmentIntoPieceOfItsSite`, `ArchaeologyClientTest.runTest`)
- **Skládání:** mřížka 3×3 v dílně, slabý artefakt ze 4 kusů, silný z 9; chybějící kusy se ukazují jako vybledlé obrysy. (`ArtifactAssembly`, testy `ArtifactGameTest.weakArtifactNeedsFourPiecesAndConsumesThem`, `ArtifactGameTest.strongArtifactNeedsNinePieces`)
- **Použití a nabíjení:** pravé tlačítko spustí schopnost, pak se artefakt nabíjí. Doma (v biomu svého naleziště, mořské i ve vodě) dvakrát rychleji. (`ArtifactItem`, `ArtifactSite.isHome`, test `GameplayGameTest.cooldownIsHalvedAtHome`)
- **Poušť:** Skarabeův amulet (25 s) skok vpřed bez pádového zranění; Sluneční disk (90 s) pálí nemrtvé kolem a léčí. (`ArtifactAbilities`, testy `GameplayGameTest.scarabDashesAndCancelsFallDamage`, `GameplayGameTest.sunDiskBurnsUndeadAndHeals`)
- **Oceán:** Mušle přílivu (20 s) vlna odhodí moby; Koruna utopenců (120 s) dva utopenci bojují 30 s za hráče. (`ArtifactAbilities`, `ArtifactAllies`, testy `ArtifactGameTest.tideShellPushesMobsAway`, `ArtifactGameTest.drownedCrownSummonsTwoAllies`)
- **Ruiny stezky:** Poutníkova lucerna (30 s) zvýrazní tvory v okolí; Kronika předků (120 s) přenese na místo oživení. (`ArtifactAbilities`, testy `GameplayGameTest.lanternMakesCreaturesGlow`, `GameplayGameTest.chronicleTakesYouToRespawn`)
- **Nether:** Kost uschlého (20 s) vystřelí lebku withera; Pekelné srdce (90 s) kruh ohně a odolnost proti ohni. (`ArtifactAbilities`, testy `GameplayGameTest.witheredBoneFiresASkull`, `GameplayGameTest.netherHeartRingsFireAndProtects`)
- **End:** Shulkerova perla (25 s) vznese moby před hráčem; Oko prázdnoty (60 s) teleport tam, kam hráč kouká. (`ArtifactAbilities`, testy `GameplayGameTest.shulkerPearlLevitatesMobsInFront`, `GameplayGameTest.voidEyeTeleportsWhereYouLook`)

### Achievementy a kreativní záložka

- **Sbírka artefaktů:** pro každé naleziště větev úlomek → slabý → silný artefakt (Písky času, Potopená tajemství, Po staré stezce, Popel minulosti, Ozvěny prázdnoty) a výzva Kurátor za všech deset artefaktů. (data `advancement/collection/*`, testy `ArchaeologyGameTest.relicCollectionTabLoads`, `GameplayGameTest.advancementsAreGrantedByItems`)
- **Kreativní záložka** „Archeologie“ se všemi předměty. (`ArchaeologyContent`, klientský test `ArchaeologyClientTest.runTest`)

### Nastavení

- **Obrazovka nastavení (Cloth Config, přibalený):** otevře se z Mod Menu nebo tlačítkem „Archeologie…“ v Možnostech; ukládá se do `config/meow-archaeology.json`. (`ArchaeologyConfig`, `ArchaeologyConfigScreen`, `ArchaeologySettings`, klientský test `CompatClientTest.runTest`)
- **Hratelnost (platí server, posílá se klientům přes `gameplay_settings`):** Četnost nových nálezů 100 % (0–300), Naleziště v Netheru a Endu 100 % (0–300, jen nová krajina), Čištění úlomku 2 s (1–10), Rychlý zlatý štětec (zapnuto), Nether a End jen netheritovým štětcem (zapnuto). (`ArchaeologyConfig.Gameplay`, testy `CompatGameTest.settingsSurviveTheNetwork`, `CompatGameTest.findsChanceScalesRolls`, `CompatGameTest.otherworldlyBrushCanBeTurnedOff`, `CompatGameTest.settingsChangeCleaningAndBrushSpeed`)
- **Tento počítač:** Naleziště na mapě (zapnuto), viz Xaero a JourneyMap níže. (`ArchaeologyConfig.Client`, bez testu vypnutí)
- **Příkazy:** mod žádné nemá.

## S dalšími mody

Každý cizí mod je volitelný (`suggests` ve `fabric.mod.json`, API jen `compileOnly`). Bez něj se nic nemění.

| Mod (id) | Co se změní | Napojení | Kód | Test | Od verze |
|---|---|---|---|---|---|
| JEI (`jei`) | stránky Čištění úlomků, Skládání artefaktů a Archeologické nálezy (naleziště, blok, štětce, šance); šipky v dílně je otevírají, „+“ přesune úlomky, štětce a kusy; info u štětců, dílny a podezřelých bloků | entrypoint `jei_mod_plugin` | `client/jei/ArchaeologyJeiPlugin`, `CleaningCategory`, `AssemblyCategory`, `FindsCategory`, `SiteFinds` | `JeiClientTest.runTest` | 0.4.0 |
| Jade (`jade`) | u dílny průběh čištění a skládaný nebo hotový artefakt; u podezřelých bloků, které potřebují netheritový štětec, „Odkryje jen netheritový štětec“; obojí posílá server | entrypoint `jade` + data provider | `compat/JadePlugin`, `TableTooltip`, `SuspiciousTooltip`, `client/compat/JadeClientPlugin` | `CompatGameTest.tableTooltipShowsCleaningAndAssembly`, `CompatClientTest.runTest` | 0.5.0 (řádek bloku ze serveru 0.6.0) |
| WTHIT (`wthit`) | totéž jako Jade | `waila_plugins.json` | `compat/WthitPlugin`, `TableTooltip`, `SuspiciousTooltip` | `CompatGameTest.tableTooltipShowsCleaningAndAssembly`, `CompatClientTest.runTest` | 0.5.0 |
| Mod Menu (`modmenu`) + Cloth Config (`cloth-config`, přibalený) | nastavení ze seznamu modů; bez Mod Menu tlačítko v Možnostech | entrypoint `modmenu` | `client/ArchaeologyModMenu`, `ArchaeologyConfigScreen` | `CompatClientTest.runTest` | 0.5.0 |
| Mody se štětci (tag `c:tools/brush`) | dílna jejich štětce bere | tag `meow_archaeology:brushes` ⊃ `#c:tools/brush` | `ArchaeologyTags` | `CompatGameTest.tableCleansWithBrushOfAnotherMod` | 0.5.0 |
| Xaero's Minimap (`xaerominimap`) + World Map (`xaeroworldmap`) | když hráč začne ometat blok naleziště, přibude bod s druhem a barvou naleziště; bloky jedné stavby dají jeden bod | payload `site_found` ze serveru, vnitřní třídy Xaero | `site/SiteMarkers`, `client/compat/MapMarkers`, `XaeroWaypoints` | `CompatClientTest.runTest` | 0.6.0 |
| JourneyMap (`journeymap`) | stejný bod jako u Xaero | API v2, entrypoint `journeymap` | `client/compat/JourneyMapWaypoints` | `CompatClientTest.runTest` | 0.6.0 |
| Dungeons and Taverns (`mr_dungeons_andtaverns`, data `nova_structures`) | úlomky v podezřelých blocích: ruiny, džunglové ruiny, krypta, toxické doupě, jeskynní komnata, osamělý strom, ruiny s kondutem, pouštní ruiny | data `loot_table/archaeology/nova_structures/*`, `ruins`, `jungle_ruins`; složka `archaelogy/` s překlepem | `ArchaeologyLoot` | `ArchaeologyGameTest.extraFindTablesForStructureMods`, `PopularModsGameTest.structureModTablesAreReal` | 0.6.0 |
| Moog's End Structures (`mes`) | endové úlomky v jeho podezřelém písku, bez netheritového štětce | data `loot_table/archaeology/mes/end_sand` | `ArchaeologyLoot` | `ArchaeologyGameTest.extraFindTablesForStructureMods` | 0.6.0 |
| Biomes O' Plenty (`biomesoplenty`) | pouštní pyramidy a studny i v jeho pouštích; naleziště Endu v jeho biomech Endu | tagy `c:is_desert`, `#minecraft:is_end`; `data/minecraft/tags/worldgen/biome/has_structure/desert_pyramid.json` | `site/ModdedBiomeSites`, `OtherworldSites` | `PopularModsGameTest.moddedBiomesGetDigSites` | 0.6.0 |
| Advanced Netherite (`advancednetherite`) | jejich 4 netheritové ingoty udělají a opraví netheritový štětec | tag `meow_archaeology:netherite_brush_materials` | `ArchaeologyTags`, `MeowArchaeology` | `CompatGameTest.advancedNetheriteIngotsMakeNetheriteBrushes` | 0.6.0 |
| LambDynamicLights (`lambdynlights`) | Poutníkova lucerna v ruce svítí (15) | data `dynamiclights/item/pilgrim_lantern.json` | — | `CompatClientTest.runTest` | 0.6.0 |
| Controlify (`controlify`) | dílna se ovládá ovladačem bez vlastního kódu (běžná obrazovka se sloty) | — | — | `CompatClientTest.runTest` (jen otevření) | 0.6.0 |

Testy běží s oblíbenými mody z Modrinth mavenu (`popularMods` v `build.gradle`, od 0.6.0): `./gradlew build runClientGameTest`.

**Známé problémy a co se úmyslně nemění**

- Sodium, Iris, Sodium Extra, Entity Culling, ImmediatelyFast, FerriteCore, Lithium, MoreCulling, C2ME, ModernFix a Particle Core: nic se nemění, jen testováno spolu.
- Moog's Voyager (`mvs`) a Soaring Structures (`mss`), Villages and Pillages, Towers of the Wild (`totw_modded`): podezřelé bloky s tabulkou nemají, pro Archeologii tam nic není.
- Ecologics: vlastní biomy nemá. 2.8.0 padá vedle Farmer's Delight; není to náš problém.
- Formations (`formations`) ve vývojovém běhu nenačte svět (jeho příkaz neprojde Fabric Command API) a potřebuje SuperMartijn642's Core Lib, který neuvádí. Formations Nether a Overworld pro 26.4 jsou sestavené pro starší Minecraft a padají. Podezřelé bloky nemají; v testech nejsou.
- Xaero nemá veřejné API: když se jeho vnitřní třídy změní, bod se jen nepřidá a do logu jde varování.
- Ovladačem (Controlify) zatím nikdo nehrál.

## S ostatními Meow mody

- **Fletching Table:** Prastará spona toulce se dá vykopat v podezřelém štěrku u stezkových ruin (asi 0,6 % z běžného a 1,5 % ze vzácného) a JEI ji ukáže mezi nálezy naleziště. Napojení je jen tady (`compat/FletchingCompat` přes `isModLoaded`, `client/jei/SiteFinds`, testy `ArchaeologyGameTest.fletchingClaspJoinsTrailFindsOnlyWhenInjected`, `JeiClientTest.runTest`); od 0.3.0, v JEI od 0.4.1.
- **Alchemy, Animal Genetics, Mob Variants:** žádné napojení v kódu. Hrají spolu v jedné instanci díky vlastním jmenným prostorům.

## Možná později

Plán: [`../Vydani/kompatibilita-plan.md`](../Vydani/kompatibilita-plan.md)

Možná později (pro 26.4 zatím nevyšlo nebo čeká):
- EMI a REI: nejdřív ověřit, jestli samy načtou JEI plugin; vlastní plugin jen kde něco chybí.
- Accessories (Trinkets): artefakt jako amulet ve slotu podle společného rozpisu slotů série.
- Patchouli: příručka archeologa, jen pokud nestačí JEI.
- YUNG's Better Desert / Jungle Temples: úlomky do jejich podezřelého písku.
- Naleziště Dungeons and Taverns na stránce nálezů v JEI.
- Just Enough Resources, EMI Loot: nálezy nalezišť v seznamu receptů.
