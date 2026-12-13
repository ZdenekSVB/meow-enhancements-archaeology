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

## Čeká na rozhodnutí

| Bod | Co by se udělalo |
|---|---|
| Dungeons and Taverns | Naše úlomky a poklady do jeho archeologických tabulek (přestavěné pouštní a džunglové chrámy). Mod pro 26.4 vyšel. |
| Sodium, Iris, LambDynamicLights | Klientský test s nimi. Mod nemá vlastní renderery entit, test by hlídal hlavně GUI dílny. |

## Možná později

Mody, které pro 26.4 Fabric zatím nevyšly (ověřeno 13. 12. 2026). Dopředu se pro ně nic nepíše.

| Mod | Co by se udělalo |
|---|---|
| EMI | Nejdřív ověřit, jestli EMI samo načte náš JEI plugin (JEMI). Vlastní plugin jen tam, kde něco chybí (S4-A). |
| REI | Totéž: nejdřív ověřit čtení JEI pluginů, pak doplnit chybějící (S4-A). |
| Accessories (Trinkets) | Artefakt jako amulet na krk. Patří do společného rozpisu slotů série (S5-A), aby se mody nepraly o místa. |
| Patchouli | Příručka archeologa, jen pokud nestačí JEI a info stránky. |
| YUNG's Better Desert Temples / Better Jungle Temples | Úlomky do jejich podezřelého písku, stejně jako u Dungeons and Taverns. |
| Just Enough Resources, EMI Loot | Nálezy nalezišť v seznamu receptů (u JEI to už dělá vlastní stránka Archeologické nálezy). |
