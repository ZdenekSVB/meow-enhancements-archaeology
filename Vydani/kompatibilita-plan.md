# Plán kompatibility s dalšími mody

Stav k 13. 12. 2026. Pravidla pro celou sérii (výběr `SERIE S1-A … S7-B`) jsou ve Standardu, bod 3.7. Spolupráce je vždy volitelná: mod se načte i bez cizích modů (`suggests`, vlastní entrypoint nebo `isModLoaded`).

## Hotovo

- **0.4.0–0.4.1: JEI.** Stránky Čištění úlomků, Skládání artefaktů a Archeologické nálezy, šipky v dílně, tlačítko „+“, info stránky. S Fletchingem i spona toulce.
- **0.5.0: Jade a WTHIT (S1-A).**
  - U archeologického stolu se ukazuje průběh čištění a skládaný nebo hotový artefakt (obsah stolu vypíše Jade i WTHIT samo).
  - U podezřelých bloků z Netheru a Endu se ukazuje, že je odkryje jen netheritový štětec.
  - Obsah stolu klient nezná, dokud stůl neotevře. Proto ho posílá server přes vlastní žádost Jade nebo WTHIT (`compat/TableTooltip`). Bez Jade nebo WTHIT na serveru se ukáže jen název bloku.
- **0.5.0: nastavení (S2-A).** Cloth Config je přibalený, obrazovka se otevírá z Mod Menu nebo tlačítkem „Archeologie…“ v Možnostech. V Hratelnosti se dá nastavit:
  - četnost nových nálezů;
  - naleziště v Netheru a Endu;
  - doba čištění;
  - rychlý zlatý štětec;
  - netheritový štětec pro Nether a End.
- **0.5.0: tagy `c:` (S6-A).**
  - Štětce jsou v `c:tools/brush`.
  - Dílna bere každý štětec z `c:tools/brush`, takže fungují i štětce z jiných modů.
  - Dávkovač se v 26.4 řídí chováním, které má štětec ve vlastních datech. Štětce z jiných modů si ho nesou samy a tento mod na to nesahá.
  - Úlomky, kusy, artefakty ani bloky do žádného existujícího tagu `c:` nepatří.

- **0.6.0: oblíbené mody (výběr `POP P1-A … P13-A`).**
  - **P4 stavby:** podezřelé bloky mají jen Dungeons and Taverns a Moog's End Structures. Úlomky se tam teď najdou:
    - D&T: tabulky `archaelogy/` (s překlepem) pro ruiny, džunglové ruiny, kryptu, toxické doupě, jeskynní komnatu, osamělý strom, ruiny s kondutem a pouštní ruiny;
    - Moog's End: `mes:archaeology/end_sand` dává úlomky Endu bez netheritového štětce.
    - Moog's Voyager a Soaring, Formations, Villages and Pillages a Towers of the Wild podezřelé bloky s tabulkou nemají. Pro Archeologii tam nic není.
    - **Formations nejde s 26.4 spustit:**
      - Formations 1.0.4 s Fabric API 0.169.3 nenačte žádný svět (`Unsupported predicate … FormationsCommand`). Navíc potřebuje SuperMartijn642's Core Lib, který v závislostech neuvádí.
      - Formations Nether a Overworld jsou pro 26.4 uvedené omylem: jsou postavené pro 1.21 a spadnou při startu (`net/minecraft/class_1935`).
      - V testech proto nejsou a do testovací instance zatím nepatří.
  - **P12 biomy:**
    - pouštní pyramidy a studny se objeví i v pouštích Biomes O' Plenty (dryland, lush desert; tag `c:is_desert`);
    - naleziště Endu jsou ve všech biomech Endu kromě středního ostrova, tedy i v těch z BOP;
    - Nether a ruiny stezky už BOP pokrývá samo.
    - Ecologics vlastní biomy nemá.
  - **P6 Advanced Netherite:** jeho čtyři netheritové ingoty vylepší diamantový štětec na netheritový a opraví ho (tag `meow_archaeology:netherite_brush_materials`). Vlastní štětce tento mod nemá.
  - **P3 mapy:** když hráč začne ometat blok naleziště, přidá se bod do Xaero's Minimap (vidí ho i World Map) a do JourneyMap.
    - Bod nese druh naleziště a barvu; blízké bloky jedné stavby dají jen jeden bod.
    - Dá se vypnout v nastavení (Tento počítač).
    - Xaero nemá veřejné API, používají se jeho vnitřní třídy. Při chybě se bod jen nepřidá.
  - **P8 Controlify:** dílna je běžná obrazovka se sloty, Controlify ji ovládá sám. Vlastní kód není potřeba.
  - **P10 optimalizace:** poutnická lucerna svítí v ruce s LambDynamicLights. Klientský test běží se všemi mody z výběru: Sodium, Iris, Sodium Extra, Entity Culling, ImmediatelyFast, FerriteCore, Lithium, MoreCulling, C2ME a Particle Core. ModernFix pro 26.4 nevyšel.
  - Řádek Jade/WTHIT o netheritovém štětci teď posílá server. Písek Moog's End v Endu ho proto nedostane omylem.

## Možná později

Mody, které pro 26.4 Fabric zatím nevyšly (ověřeno 13. 12. 2026). Dopředu se pro ně nic nepíše.

| Mod | Co by se udělalo |
|---|---|
| EMI | Nejdřív ověřit, jestli EMI samo načte náš JEI plugin (JEMI). Vlastní plugin jen tam, kde něco chybí (S4-A). |
| REI | Totéž: nejdřív ověřit čtení JEI pluginů, pak doplnit chybějící (S4-A). |
| Accessories (Trinkets) | Artefakt jako amulet na krk. Patří do společného rozpisu slotů série (S5-A), aby se mody nepraly o místa. |
| Patchouli | Příručka archeologa, jen pokud nestačí JEI a info stránky. |
| YUNG's Better Desert Temples / Better Jungle Temples | Úlomky do jejich podezřelého písku, stejně jako u Dungeons and Taverns. |
| ModernFix | Jen do klientského testu (P10), až vyjde pro 26.4. |
| Naleziště Dungeons and Taverns v JEI | Stránka Archeologické nálezy zatím ukazuje jen vanilla naleziště a Nether a End. |
| Just Enough Resources, EMI Loot | Nálezy nalezišť v seznamu receptů (u JEI to už dělá vlastní stránka Archeologické nálezy). |
