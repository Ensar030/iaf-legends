"""Bestiary pages of Ice and Fire: Legends: the text files the bestiary screen reads (IaF looks them up in its own namespace).

Usage: python -I tools/gen_bestiary.py <src/main/resources/assets/iceandfire/lang/bestiary dir>
Writes <lang>_0/legends_<topic>_<n>.txt. The page names and titles are registered in code (LegendsBestiary) and in the lang files.
German is written without umlauts: the bestiary has its own bitmap font.
"""
import sys
import textwrap
from pathlib import Path

WIDTH, MAX_LINES = 34, 19

PAGES = {
    "legends_unicorn": {
        "en": ["Unicorns graze flower forests,\nmeadows and cherry groves in\nsmall herds and shy away from\nmonsters.\n\nThey are tamed like horses, and\na tame one can be ridden without\na saddle. Every few seconds its\naura heals its owner and his pets.\n\nOnly an adult killed by a player\nleaves a horn. The Potion of\nPurity brewed from it clears all\nharmful effects."],
        "de": ["Einhoerner grasen in Blumenwaeldern,\nauf Wiesen und in Kirschhainen in\nkleinen Herden und meiden\nMonster.\n\nSie werden wie Pferde gezaehmt und\nlassen sich dann ohne Sattel\nreiten. Alle paar Sekunden heilt\nihre Aura den Besitzer und seine\nHaustiere.\n\nNur ein erwachsenes, von einem\nSpieler getoetetes Einhorn laesst\nein Horn fallen. Der Trank der\nReinheit daraus entfernt alle\nschaedlichen Effekte."],
    },
    "legends_dread": {
        "en": ["Every mausoleum holds a sealed\nDread Portal. It wakes only when\nnine Dread Portal Shards are set\ninto its keystone. The shards lie\nin mausoleum chests, rarely more\nthan two to a tomb.\n\nBeyond the portal lies the\nDreadlands: a frozen night under\nan everlasting snowstorm.",
               "In her castle waits Cryona, the\nDread Queen, with the undead ice\ndragon Black Frost. Her minions\ncome in waves, and she fights in\ntwo phases.\n\nWhoever wears her crown and hits\nBlack Frost with three fully\ncharged shots of the Queen's staff\ntames the dragon.\n\nFrom her remains Dreadsteel can be\nforged with Black Frost's blood."],
        "de": ["Jedes Mausoleum birgt ein\nversiegeltes Dread-Portal. Es\nerwacht erst, wenn neun Dread-\nPortalscherben in seinen Schluss-\nstein gesetzt sind. Die Scherben\nliegen in Mausoleumstruhen, selten\nmehr als zwei pro Gruft.\n\nHinter dem Portal liegen die\nDreadlands: gefrorene Nacht unter\neinem ewigen Schneesturm.",
               "In ihrer Burg wartet Cryona, die\nDread Queen, mit dem untoten\nEisdrachen Black Frost. Ihre\nDiener kommen in Wellen, und sie\nkaempft in zwei Phasen.\n\nWer ihre Krone traegt und Black\nFrost mit drei voll aufgeladenen\nSchuessen des Stabs trifft, zaehmt\nden Drachen.\n\nAus Black Frosts Blut laesst sich\nDreadstahl schmieden."],
    },
    "legends_werewolf": {
        "en": ["By day they pass as hermits. By\nnight they are wolf-men, and only\nsilver hurts them.\n\nTheir bite carries a curse. The\ninfected turn into werewolves at\nnight, stronger and faster, and\nthe curse is cured in one way\nonly: by dying to a silver\nweapon.",
               "Without a Wolf Amulet the wolf is\na berserker and tears apart all\nthat comes close. Carried in the\ninventory, the amulet keeps the\nmind clear and lets the bearer\nchange shape at will (key V).\n\nWolfsbane protects against the\nbite. Moonhide armour is cut from\nthe pelts."],
        "de": ["Am Tag gelten sie als Einsiedler.\nNachts sind sie Wolfsmenschen, und\nnur Silber verletzt sie.\n\nIhr Biss traegt einen Fluch. Die\nAngesteckten verwandeln sich\nnachts in Werwoelfe, staerker und\nschneller, und der Fluch heilt auf\neine Weise: durch den Tod von\neiner Silberwaffe.",
               "Ohne Wolfsamulett ist der Wolf\nein Berserker und zerfleischt\nalles in seiner Naehe. Im Inventar\ngetragen, haelt das Amulett den\nVerstand klar und erlaubt den\nGestaltwechsel nach Belieben\n(Taste V).\n\nWolfsbann schuetzt vor dem Biss.\nMondfell-Ruestung wird aus den\nPelzen gefertigt."],
    },
    "legends_kraken": {
        "en": ["In the cold deep sea lies a lair\nin the dark. The Kraken sleeps\nthere, until noise or an Abyssal\nLure wakes it.\n\nIt has eight tentacles, and each\ncan be severed. A Kraken without\ntentacles is easy prey, a Kraken\nwith them drags ships under.\n\nIt leaves a beak, tentacles, ink,\nand rarely the Kraken's Grasp."],
        "de": ["In der kalten Tiefsee liegt ein\nHort im Dunkel. Dort schlaeft der\nKraken, bis Laerm oder ein\nAbgrundlockruf ihn weckt.\n\nEr hat acht Tentakel, und jeder\nlaesst sich abtrennen. Ein Kraken\nohne Tentakel ist leichte Beute,\neiner mit ihnen zieht Schiffe\nin die Tiefe.\n\nEr hinterlaesst Schnabel, Tentakel,\nTinte und selten den Griff des\nKrakens."],
    },
    "legends_vampire": {
        "en": ["Cave vampires hunt in the dark,\ncastle nobles rule from their\nhalls, and above them stands the\nVampire Lord.\n\nSilver hurts them, garlic keeps\nthem away, and the sun burns\nthem. What they bite, they drink:\nthey heal with every wound.\n\nTheir spoils: fangs, vials of\nblood, a cloak of the night and,\nfrom the Lord, the Sanguine Blade."],
        "de": ["Hoehlenvampire jagen im Dunkeln,\nBurgadel herrscht in seinen\nHallen, und ueber ihnen steht der\nVampirlord.\n\nSilber verletzt sie, Knoblauch\nhaelt sie fern, und die Sonne\nverbrennt sie. Was sie beissen,\ntrinken sie: Mit jeder Wunde\nheilen sie sich.\n\nIhre Beute: Zaehne, Blutflaeschchen,\nein Umhang der Nacht und vom Lord\ndie Blutklinge."],
    },
    "legends_goblin": {
        "en": ["Goblins live in tribes: green\nforest goblins in camps behind\npalisades, grey cave goblins in\nwarrens under the hills. The\ntribes are at war with each other.\n\nEach tribe follows a Chief, or in\nthe caves a King. They throw\nbombs, poison their daggers and\nride wolves and spiders.",
               "A Chief drops a totem that\ncalls his tribe to arms. A King\ndrops a crown, heavy to wear.\n\nTribal banners are woven in the\ntribe's colour."],
        "de": ["Goblins leben in Staemmen: gruene\nWaldgoblins in Lagern hinter\nPalisaden, graue Hoehlengoblins in\nBauen unter den Huegeln. Die\nStaemme liegen im Krieg.\n\nJeder Stamm folgt einem Haeuptling,\nin den Hoehlen einem Koenig. Sie\nwerfen Bomben, vergiften ihre\nDolche und reiten Woelfe und\nSpinnen.",
               "Ein Haeuptling laesst ein Totem\nfallen, das seinen Stamm zu den\nWaffen ruft. Ein Koenig eine\nKrone, schwer zu tragen.\n\nStammesbanner werden in der Farbe\ndes Stammes gewebt."],
    },
    "legends_ifrit": {
        "en": ["The lord of flame has no cave. In\nthe Nether a basalt island holds\nhis altar, ringed by a moat of\nlava. A Primordial Ember on the\naltar calls him.\n\nHe hovers out of reach, hurls\nfireballs and lets lava burst\nunder his enemies, but the lava\nis announced by flames. Under\nhalf health he splits off fire\nclones. Cold and water hurt him.",
               "He leaves the Primordial Ring:\nin hand it makes its bearer immune\nto fire and lava and fast in lava,\nand a key press (G) sends a beam\nof flame. Sneaking puts fires out."],
        "de": ["Der Herr der Flammen hat keine\nHoehle. Im Nether traegt eine\nBasaltinsel seinen Altar, von\neinem Lavagraben umringt. Eine\nUrglut auf dem Altar ruft ihn.\n\nEr schwebt ausser Reichweite, wirft\nFeuerbaelle und laesst Lava unter\nseinen Feinden ausbrechen, doch\nFlammen kuendigen sie an. Unter der\nHaelfte spaltet er Feuerklone ab.\nKaelte und Wasser schaden ihm.",
               "Er hinterlaesst den Primordialring:\nIn der Hand macht er immun gegen\nFeuer und Lava und schnell in Lava,\nund eine Taste (G) sendet einen\nFlammenstrahl. Schleichen loescht\nFeuer."],
    },
    "legends_aeon": {
        "en": ["The Ender Dragon has changed. It\nflies, perches and fights by its\nold rules, with its crystals and\nits boss bar, but it wears the\nbody of a lightning dragon and\nits fire is gone: instead it\nfires a violet laser that burns\nwhatever it sweeps over.\n\nThe beam is aimed ahead of its\ntarget and turns only slowly, so\nkeep moving.",
               "It leaves the artifact The End of\nEternity: with it, time and\nweather bend to the bearer's\nlevels. Held in the off hand, it\nturns back a deadly blow.\n\nIts egg hatches by lightning into\na stage 6 dragon that can leap\nbetween dimensions (key J)."],
        "de": ["Der Enderdrache hat sich\nveraendert. Er fliegt, landet und\nkaempft nach seinen alten Regeln,\nmit Kristallen und Bossleiste,\ntraegt aber den Koerper eines\nBlitzdrachen, und sein Feuer ist\nweg: Stattdessen feuert er einen\nvioletten Laser, der brennt, was\ner ueberstreicht.\n\nDer Strahl zielt vor das Ziel und\ndreht nur langsam: Bleib in\nBewegung.",
               "Er hinterlaesst das Artefakt Das\nEnde der Ewigkeit: Damit beugen\nsich Zeit und Wetter den Leveln\ndes Traegers. In der Nebenhand\nmacht es einen toedlichen Schlag\nrueckgaengig.\n\nSein Ei schluepft durch Blitz zu\neinem Stage-6-Drachen, der\nzwischen Dimensionen springt\n(Taste J)."],
    },
    "legends_automaton": {
        "en": ["In the deserts and badlands stand\nthe Clockwork Foundries, walled\nyards with a copper hall. Here\nthe Automaton Creator sleeps in\nhis mech, until someone comes\nnear.\n\nHis gatling rains arrows, his\nstep shakes the ground after a\nwarning, and he builds Barb\nWheels, which shoot, and\nBladeseekers, which cut.",
               "Under half health he charges and\nfights twice as fast. If he\nfalls, the machines he built\nfall silent.\n\nHe leaves a core and clockwork\ngears. Four gears, a core and an\niron ingot make a Control Rod:\nuse it on a machine to make it\nyours, sneak-use to set it free."],
        "de": ["In Wuesten und Tafelbergen stehen\ndie Uhrwerk-Giessereien, ummauerte\nHoefe mit einer Kupferhalle. Hier\nschlaeft der Automaton-Schoepfer\nin seinem Mech, bis jemand\nnaeher kommt.\n\nSeine Gatling laesst Pfeile\nregnen, sein Stampfen bebt nach\neiner Warnung, und er baut\nStachelraeder, die schiessen, und\nKlingensucher, die schneiden.",
               "Unter der Haelfte stuermt er und\nkaempft doppelt so schnell. Faellt\ner, verstummen die Maschinen, die\ner gebaut hat.\n\nEr hinterlaesst einen Kern und\nUhrwerkzahnraeder. Vier Zahnraeder,\nein Kern und ein Eisenbarren\nergeben einen Steuerstab: Auf eine\nMaschine angewendet gehoert sie\ndir, schleichend wird sie frei."],
    },
}


def main(out: Path):
    for lang in ("en", "de"):
        folder = out / f"{'en_us' if lang == 'en' else 'de_de'}_0"
        folder.mkdir(parents=True, exist_ok=True)
        for name, texts in PAGES.items():
            for i, page in enumerate(texts[lang]):
                lines = page.split("\n")
                assert len(lines) <= MAX_LINES, f"{name} {lang} page {i}: {len(lines)} lines"
                assert all(len(l) <= WIDTH + 2 for l in lines), f"{name} {lang} page {i}: {max(lines, key=len)}"
                (folder / f"{name}_{i}.txt").write_text("\r\n".join(lines) + "\r\n", encoding="utf-8", newline="")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
