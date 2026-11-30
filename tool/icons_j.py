"""Иконки: рыба по видам (форма и окраска вида), рыбные консервы и икра (было 60 × 🐟)."""
import math
from iconlib import *  # noqa: F401,F403
from icons_b import dots, leaf
from icons_c import fish


def spots(pts, c, r=2.2, op=.9):
    def d(I):
        for x, y in pts:
            I.c(x, y, r, c, op)
    return d


def bars(c, xs, w=4, top=40, bot=70, op=.55, slant=3):
    def d(I):
        for x in xs:
            I.line(f'M{x} {top}Q{x + slant} {(top + bot) / 2} {x - slant} {bot}', c, w, op)
    return d


def stripe(c, y=62, w=5, op=.85):
    def d(I):
        I.line(f'M18 {y}Q60 {y - 5} 100 {y + 1}', c, w, op)
    return d


def both(*fs):
    def d(I):
        for fn in fs:
            fn(I)
    return d


def eye(I, x, y, r=3.8, iris='#1b1b22'):
    I.c(x, y, r, '#f4f1ea')
    I.c(x, y, r * .66, iris)
    I.c(x - r * .25, y - r * .25, r * .24, '#fff')


def reg(slug, product, **kw):
    icon(slug, product)(lambda I: fish(I, **kw))


# ---------------- плоские рыбы (вид сверху, оба глаза на одной стороне) ----------------
def flat(I, c, rx, ry, spot=None, sr=3, n=10, fringe=None, bumps=False):
    I.shadow(rx=48, cy=108, ry=6)
    fringe = fringe or dk(c, .2)
    with I.at(64 - max(0, rx - 36), 62, 1 if rx < 40 else .94, -18):
        I.p(f'M{rx - 4} -4L{rx + 20} -16Q{rx + 15} 0 {rx + 20} 16L{rx - 4} 4Z', I.rg(fringe, .35, .3))
        I.p(f'M{-rx - 3} 0C{-rx} {-ry * 1.45} {rx * .55} {-ry * 1.5} {rx + 1} 0C{rx * .55} {ry * 1.5} {-rx} {ry * 1.45} {-rx - 3} 0Z', fringe)
        for k in range(-4, 5):
            x = k * rx / 5.4
            h = ry * (1 - (k / 7) ** 2)
            I.line(f'M{f(x)} {f(-h)}l3 {f(-h * .16)}M{f(x)} {f(h)}l3 {f(h * .16)}', lt(fringe, .3), 1, .7)
        body = f'M{-rx} 0C{-rx + 6} {-ry} {rx * .5} {-ry * 1.05} {rx - 2} 0C{rx * .5} {ry * 1.05} {-rx + 6} {ry} {-rx} 0Z'
        I.p(body, I.rg(c, .4, .3))
        with I.clip(body):
            if spot:
                for i in range(n):
                    a, t = i * 2.39996 + 1, math.sqrt((i + .5) / n)
                    x, y = 6 + math.cos(a) * rx * .72 * t, math.sin(a) * ry * .72 * t
                    if bumps:
                        I.c(x + .8, y + .8, sr, dk(c, .35), .8)
                        I.c(x, y, sr * .75, spot)
                    else:
                        I.c(x, y, sr, spot, .85)
        I.line(f'M{-rx + 20} 1Q0 -4 {rx - 4} 0', dk(c, .25), 1.2, .6)
        I.line(f'M{-rx + 17} {-ry * .5}Q{-rx + 26} 0 {-rx + 17} {ry * .5}', dk(c, .3), 1.6, .6)
        eye(I, -rx + 9, -8, 4)
        eye(I, -rx + 12, 4, 3.4)
        I.line(f'M{-rx + 1} 6q5 3 8 1', dk(c, .4), 1.4)
        I.hl(-4, -ry * .5, rx * .4, 3.5, -4, .5)


icon('halibut', 'Halibut')(lambda I: flat(I, '#5f6b3e', 42, 24, '#8a9660', 4, 9))
icon('flounder', 'Flounder')(lambda I: flat(I, '#8a6538', 38, 30, '#4e3218', 3, 18))
icon('plaice', 'Plaice')(lambda I: flat(I, '#7a6248', 39, 27, '#f47a1c', 3.8, 11))
icon('sole', 'Sole')(lambda I: flat(I, '#d2ac74', 46, 17, '#8a6a42', 1.5, 22, '#a8804e'))
icon('turbot', 'Turbot')(lambda I: flat(I, '#77705c', 35, 35, '#cfc6a8', 3.2, 13, bumps=True))


@icon('skate', 'Skate')
def ic_skate(I):
    I.shadow(rx=44, cy=110, ry=5)
    I.line('M64 82Q70 100 92 108', '#8a6a50', 4)
    I.p('M64 20C72 34 92 44 116 56C100 62 82 78 70 90Q64 84 58 90C46 78 28 62 12 56C36 44 56 34 64 20Z', I.rg('#a8805c', .4, .35))
    I.line('M64 30V82', '#6a4a32', 2, .6)
    dots(I, 40, 56, 16, 8, 10, 1.8, '#e8d4b0', .85)
    dots(I, 88, 56, 16, 8, 10, 1.8, '#e8d4b0', .85, seed=2)
    eye(I, 57, 40, 3.4); eye(I, 71, 40, 3.4)
    I.hl(46, 48, 14, 4, -28, .5)


# ---------------- силуэты, которые не спутать ----------------
@icon('swordfish', 'Swordfish')
def ic_swordfish(I):
    I.shadow(rx=46, cy=108, ry=6)
    I.p('M40 62L2 56L40 70Z', I.vg('#6a7894', '#3e4a66'))
    I.p('M92 66L118 36Q108 66 118 98Z', I.rg('#2f3f66', .35, .3))
    I.p('M52 52Q56 20 74 22Q64 36 70 52Z', '#27355a')
    body = 'M32 62C44 44 76 44 98 64C80 84 46 86 30 70Z'
    I.p(body, I.vg('#34497a', '#d4dce6'))
    I.p('M58 72Q66 88 76 92Q72 80 74 72Z', '#2f3f66')
    eye(I, 46, 61, 4.2)
    I.hl(66, 56, 16, 3.5, 4, .55)


@icon('mahi_mahi', 'Mahi-Mahi')
def ic_mahi(I):
    I.shadow(rx=48, cy=108, ry=6)
    I.p('M90 66L118 42Q108 66 116 90Z', I.rg('#e8c81a', .4, .3))
    I.p('M22 46C40 26 80 36 98 62L92 62C72 48 48 44 30 44Z', '#1f6fc0')
    body = 'M18 78C14 52 24 38 42 40C68 42 86 56 96 66C76 78 52 90 30 88C22 86 19 83 18 78Z'
    I.p(body, I.vg('#2f9a5a', '#f8d82a'))
    with I.clip(body):
        dots(I, 58, 66, 34, 16, 20, 1.8, '#1f7ac0', .85)
    eye(I, 32, 66, 4.4)
    I.line('M18 78q8 2 12 -1', '#8a6a10', 1.4)
    I.hl(40, 50, 12, 4, 14, .6)


@icon('monkfish', 'Monkfish')
def ic_monkfish(I):
    I.shadow(rx=48, cy=108)
    I.p('M80 62L116 46Q108 66 116 82L84 76Z', I.rg('#6a5236', .35, .3))
    I.p('M10 66C10 40 40 32 62 40C80 46 96 62 100 70C82 82 66 96 40 94C20 92 10 82 10 66Z', I.rg('#8a6e4a', .35, .35))
    I.p('M12 70C26 60 52 62 62 72C52 86 24 86 12 70Z', '#3a1c14')
    for x, y, s in ((18, 66, 1), (28, 63, 1), (39, 63.5, 1), (50, 66, 1), (20, 76, -1), (31, 81, -1), (42, 81, -1), (52, 77, -1)):
        I.p(f'M{x} {y}l3.5 {7 * s}l3.5 {-7 * s}Z', '#f6f0de')
    I.line('M44 40Q36 18 20 20', '#6a5236', 2)
    I.c(20, 20, 4, I.rg('#d8b87a', .5, .2))
    eye(I, 42, 48, 4.6, '#6a4a10'); eye(I, 62, 52, 3.6, '#6a4a10')
    dots(I, 74, 68, 18, 10, 14, 1.4, '#5a4026', .8)
    I.hl(30, 46, 10, 3.5, -20, .45)


@icon('opah', 'Opah')
def ic_opah(I):
    I.shadow(rx=40, cy=112, ry=5)
    I.p('M92 66L116 48Q108 66 116 86Z', '#e0262e')
    I.p('M52 30Q62 4 84 14Q70 24 76 36Z', '#e0262e')
    I.p('M56 94Q60 116 80 112Q70 102 74 90Z', '#e0262e')
    body = 'M16 66C18 40 38 24 62 26C86 28 98 48 98 64C96 86 78 100 56 98C34 96 18 84 16 66Z'
    I.p(body, I.vg('#47609a', '#f2706a'))
    with I.clip(body):
        dots(I, 60, 62, 38, 32, 26, 2.4, '#fbf4f4', .9)
    I.p('M46 66Q70 70 72 90Q54 84 46 66Z', '#e0262e')
    eye(I, 32, 56, 5.4, '#3a2a10')
    I.line('M17 70q6 3 10 0', '#c0222a', 2)
    I.hl(48, 40, 12, 6, -20, .55)


@icon('john_dory', 'John Dory')
def ic_john_dory(I):
    I.shadow(rx=40, cy=112, ry=5)
    I.p('M90 66L116 50Q110 66 116 82Z', I.rg('#9a8a4a', .35, .3))
    for i, x in enumerate((46, 55, 64, 73, 81)):
        I.line(f'M{x} {40 + i * 2}Q{x + 8} {14 + i * 3} {x + 20} {8 + i * 6}', '#6a5a2a', 2.2)
    body = 'M14 70C20 52 34 32 58 32C82 34 94 52 96 66C90 86 74 98 54 96C36 94 20 86 14 70Z'
    I.p(body, I.rg('#b4a468', .45, .35))
    I.c(60, 66, 13, '#e8d890')
    I.c(60, 66, 9.5, I.rg('#2a2418', .35, .3))
    I.line('M36 44Q44 66 36 88M76 44Q82 66 76 88', '#8a7a3e', 1.4, .6)
    eye(I, 30, 58, 4.8, '#4a3a10')
    I.line('M14 70l12 6', '#6a5a2a', 2.4)
    I.hl(46, 46, 11, 4, -25, .5)


@icon('sturgeon', 'Sturgeon')
def ic_sturgeon(I):
    I.shadow(rx=50, cy=102, ry=5)
    I.p('M94 64L124 38Q114 58 108 66L116 80L94 70Z', I.rg('#4e5660', .35, .3))
    body = 'M2 62C18 58 26 50 44 50C68 50 86 58 100 64C84 74 66 80 44 80C28 80 20 68 2 62Z'
    I.p(body, I.vg('#48525e', '#d8d8cc'))
    for i in range(8):
        x = 30 + i * 8.6
        y = 52 + (0 if i < 4 else (i - 3) * 1.8)
        I.p(f'M{f(x - 4)} {f(y + 1)}L{f(x + 1)} {f(y - 6)}L{f(x + 4)} {f(y + 1)}Z', '#b8bcb4')
        I.p(f'M{f(x - 3)} 66l3.5 -3l3.5 3l-3.5 3Z', '#c8ccc2', .9)
    I.line('M14 66l-1 9M19 68l0 9M24 70l1 8', '#4e5660', 1.4)
    eye(I, 24, 59, 2.8)
    I.hl(46, 56, 16, 2.5, 2, .55)


@icon('pink_salmon', 'Pink Salmon')
def ic_pink_salmon(I):  # горбуша: горб и крючковатая челюсть
    I.shadow(rx=48, cy=108, ry=6)
    I.p('M90 66L118 46Q110 66 118 88L90 72Z', I.rg('#5a6a62', .35, .3))
    body = 'M10 70C14 62 22 58 30 52C40 26 66 32 78 48C86 56 92 62 96 66C82 78 62 86 42 84C26 84 14 78 18 74L10 76L14 70Z'
    I.p(body, I.vg('#4a6a5a', '#f0a8a0'))
    with I.clip(body):
        dots(I, 66, 48, 28, 12, 20, 1.8, '#1f2a24', .85)
        I.line('M22 68Q58 64 96 66', '#e87a86', 7, .6)
    dots(I, 104, 62, 8, 14, 6, 1.6, '#1f2a24', .85)
    I.p('M46 82Q54 96 66 94Q58 88 60 82Z', '#5a6a62')
    eye(I, 28, 62, 3.8)
    I.hl(48, 44, 11, 4, -14, .55)


reg('coho_salmon', 'Coho Salmon', back='#2f5a72', belly='#e8eef0', depth=.95,
    pattern=both(stripe('#d8303e', 66, 11, .75), spots([(40, 50), (50, 47), (60, 52), (70, 49), (80, 55), (55, 55)], '#12202a', 1.6)))
reg('chum_salmon', 'Chum Salmon', back='#4a6a5e', belly='#e4e4d4', depth=1.0,
    pattern=bars('#9a3a6a', (40, 52, 64, 76, 86), 5.5, 50, 82, .6, 6))
reg('arctic_char', 'Arctic Char', back='#2f4a3a', belly='#f4662a', fin='#d8481e', depth=.9,
    pattern=spots([(38, 54), (46, 60), (54, 52), (62, 58), (70, 53), (78, 60), (50, 66), (66, 66), (84, 62)], '#ffd0d8', 2.4))
reg('haddock', 'Haddock', back='#5a5e70', belly='#e8eaee', depth=1.05, barbels=True,
    pattern=both(lambda I: I.line('M30 60Q60 50 96 62', '#1c1c26', 1.8, .9), lambda I: I.e(50, 62, 6, 7, '#14141c', .92)))
reg('hake', 'Hake', back='#6a7686', belly='#f2f2f4', depth=.62, length=1.06,
    pattern=lambda I: I.line('M26 62Q60 57 96 63', '#394458', 1.4, .8))
reg('perch', 'Perch', back='#5a7a1e', belly='#f2e88a', fin='#f2541e', depth=1.15, length=.95,
    pattern=bars('#1e300a', (46, 58, 70, 82), 6, 38, 70, .75, 2))
reg('zander', 'Zander', back='#5c6a4a', belly='#dfe4d0', fin='#8a9068', depth=.75, length=1.06,
    pattern=both(bars('#2c3626', (40, 50, 60, 70, 80), 3.6, 46, 66, .75, 1),
                 spots([(96, 56), (100, 70)], '#2c3626', 1.8)))
reg('dorado', 'Dorado', back='#8a98a8', belly='#f6f6f4', depth=1.35, length=.88,
    pattern=both(lambda I: I.line('M26 52Q32 56 28 66', '#f2b81a', 6, .95), spots([(46, 50)], '#2a2a34', 4, .8),
                 stripe('#b8c0ca', 58, 2)))
reg('sea_bream', 'Sea Bream', back='#d87890', belly='#fbe4e4', fin='#e8607a', depth=1.38, length=.86,
    pattern=spots([(44, 48), (56, 46), (68, 50), (50, 56), (62, 58), (76, 58)], '#7ac8f0', 1.7))
reg('red_snapper', 'Red Snapper', back='#c8161e', belly='#f8a08a', fin='#e8302a', depth=1.2, length=.96, tail='fan',
    pattern=bars('#f46a5a', (50, 62, 74), 2.4, 44, 82, .6, 5))
reg('yellowtail', 'Yellowtail', back='#2f4e78', belly='#eef2f4', fin='#f2c01a', depth=.85, length=1.05,
    pattern=stripe('#ffd21a', 62, 6, .95))
reg('grouper', 'Grouper', back='#6a4426', belly='#c8a070', depth=1.45, length=.95, tail='fan',
    pattern=spots([(36, 50), (48, 42), (60, 50), (74, 46), (84, 58), (44, 62), (56, 70), (70, 64), (80, 74), (40, 78), (66, 80)], '#e8d0a0', 3.4, .75))
reg('barramundi', 'Barramundi', back='#4e6a62', belly='#eceadc', fin='#c8a840', depth=1.18, length=1.0, tail='fan',
    pattern=bars('#a8b4a0', (48, 58, 68, 78, 88), 1.4, 42, 84, .7, 4))
reg('wahoo', 'Wahoo', back='#12386e', belly='#d8e4f0', depth=.58, length=1.1,
    pattern=bars('#38c0e8', (40, 49, 58, 67, 76, 85), 3, 46, 66, .85, 3))
reg('rockfish', 'Rockfish', back='#d8401e', belly='#f8b070', fin='#f27a2a', depth=1.3, length=.9, tail='fan',
    pattern=both(bars('#8a1e12', (46, 64, 82), 8, 38, 70, .5, 5),
                 lambda I: I.line('M34 44l4 -7M42 40l3 -8M51 38l3 -8', '#8a1e12', 2)))
reg('lingcod', 'Lingcod', back='#3e5a42', belly='#b8b078', depth=.82, length=1.05, tail='fan',
    pattern=spots([(32, 54), (44, 60), (52, 50), (62, 62), (72, 54), (82, 66), (56, 72), (40, 70), (88, 58)], '#8a5a1e', 4, .7))
reg('shad', 'Shad', back='#3e7a8a', belly='#f4f6f6', fin='#8ab0b8', depth=1.1, length=.95,
    pattern=spots([(38, 56), (47, 54), (55, 54), (63, 56)], '#123038', 2.6))
reg('sablefish', 'Sablefish', back='#14161e', belly='#7a7e8a', depth=.8, length=1.04,
    pattern=spots([(46, 52), (66, 56), (80, 60)], '#4a505e', 3, .7))


# ---------------- мелкая рыба связкой ----------------
def small(I, x, y, back, belly, rot=0, k=1.0, line=None):
    with I.at(x, y, k, rot):
        I.p('M28 0L42 -9Q38 0 42 9Z', dk(back, .1))
        body = 'M-40 0C-30 -12 10 -12 30 0C10 11 -30 11 -40 0Z'
        I.p(body, I.vg(back, belly))
        if line:
            I.line('M-26 -1Q0 -3 28 0', line, 2, .85)
        eye(I, -29, -2, 3)
        I.hl(-6, -5, 14, 1.8, 0, .6)


@icon('capelin', 'Capelin')
def ic_capelin(I):
    I.shadow(rx=46)
    for x, y, r in ((66, 42, -8), (60, 64, 4), (70, 86, -3)):
        small(I, x, y, '#6a7a42', '#e8ecd8', r, 1.05, '#2e3a1a')


@icon('smelt', 'Smelt')
def ic_smelt(I):
    I.shadow(rx=46)
    for x, y, r in ((62, 52, 18), (66, 78, -14)):
        small(I, x, y, '#8ab0c0', '#fbfcfc', r, 1.15, '#d8e8f4')


@icon('baltic_sprats', 'Baltic Sprats')
def ic_baltic_sprats(I):
    I.shadow(rx=46, cy=108)
    I.e(64, 90, 52, 17, I.rg('#e8e0d0', .3, .25))
    for x, y, r in ((52, 58, -24), (66, 70, -16), (58, 86, -8), (76, 88, -22)):
        small(I, x, y, '#8a4a0e', '#f2b83a', r, .95)


# ---------------- переработанная рыба ----------------
@icon('smoked_mackerel', 'Smoked Mackerel')
def ic_smoked_mackerel(I):
    fish(I, '#7a4a10', '#f6bc3c', '#8a5a14', depth=.85,
         pattern=bars('#3a2006', (36, 45, 54, 63, 72, 81), 3, 44, 62, .85, 5))
    I.line('M36 108L98 100', '#c8a46a', 3)


@icon('kippers', 'Kippers')
def ic_kippers(I):  # распластанная копчёная сельдь
    I.shadow(rx=44)
    with I.at(64, 64, 1, -28):
        I.p('M34 -4L52 -18L46 0L52 18L34 4Z', I.rg('#8a4a10', .35, .3))
        body = 'M-48 0C-38 -32 8 -34 36 0C8 34 -38 32 -48 0Z'
        I.p(body, I.rg('#8a460e', .3, .35))
        I.p('M-38 0C-28 -24 6 -26 28 0C6 26 -28 24 -38 0Z', I.rg('#e8861c', .45, .25))
        I.line('M-38 0H28', '#f8d8a0', 3)
        for x in (-28, -18, -8, 2, 12):
            I.line(f'M{x} -1l8 -12M{x} 1l8 12', '#f6c470', 1.2, .8)
        eye(I, -39, -9, 3)
        I.hl(-14, -14, 14, 3.5, -8, .5)


def plate(I, c='#f2ede4'):
    I.shadow(rx=52, cy=108)
    I.e(64, 86, 56, 24, dk(c, .22))
    I.e(64, 83, 56, 24, I.rg(c, .35, .18))
    I.e(64, 83, 44, 17, dk(c, .06))


def onion_ring(I, x, y, k=1):
    I.add(f'<ellipse cx="{x}" cy="{y}" rx="{f(11 * k)}" ry="{f(6 * k)}" fill="none" stroke="#f6eef6" stroke-width="3"/>')
    I.add(f'<ellipse cx="{x}" cy="{y}" rx="{f(11 * k)}" ry="{f(6 * k)}" fill="none" stroke="#a8548a" stroke-width="1"/>')


@icon('salted_herring', 'Salted Herring')
def ic_salted_herring(I):
    plate(I)
    for i, x in enumerate((34, 52, 70, 88)):
        with I.at(x, 78, 1, 14):
            I.p('M-9 -20Q4 -24 9 -18L11 18Q0 24 -9 16Z', I.vg('#4a6078', '#8aa0b4'))
            I.p('M-6 -17Q3 -20 6 -15L8 15Q0 20 -6 13Z', I.rg('#c89a90', .45, .2))
            I.line('M0 -15L2 14', '#f4e0d8', 1.2)
    onion_ring(I, 44, 62); onion_ring(I, 78, 94, .9)


@icon('salted_salmon', 'Salted Salmon')
def ic_salted_salmon(I):
    plate(I, '#34404e')
    for i, x in enumerate((30, 46, 62, 78, 94)):
        with I.at(x, 80, 1, 22):
            I.p('M-10 -24Q6 -28 11 -18Q14 6 6 20Q-4 24 -10 14Q-4 -4 -10 -24Z', I.rg('#f2602a', .4, .3))
            I.line('M-6 -18Q4 -6 0 16M2 -20Q10 -8 7 8', '#fbc0a0', 1.4, .9)
    dots(I, 62, 76, 40, 14, 22, 1.2, '#ffffff', .95)


@icon('pickled_herring', 'Pickled Herring')
def ic_pickled_herring(I):
    I.shadow(rx=40)
    I.p('M34 46H94V104Q94 112 84 112H44Q34 112 34 104Z', I.cyl('#d8ecd8', .5, .25), .65)
    for x, r in ((46, -8), (64, 4), (82, -6)):
        with I.at(x, 80, 1, r):
            I.p('M-8 -28Q6 -30 8 -22L7 24Q0 30 -7 24Z', I.vg('#6a8498', '#d8e4ea'))
            I.p('M-5 -24Q3 -26 4 -20L3 20Q0 24 -4 20Z', '#c8a8a8', .8)
    onion_ring(I, 54, 68, .8); onion_ring(I, 76, 92, .8)
    dots(I, 64, 86, 24, 18, 10, 1.4, '#4a3a22')
    I.r(38, 50, 4, 54, 2, '#fff', .55)
    I.r(31, 30, 66, 18, 4, I.cyl('#2f6fa8', .45, .4))
    I.e(64, 31.5, 31, 2.5, '#8ab8e0')


def finger(I, x, y, rot, bitten=False):
    with I.at(x, y, 1, rot):
        I.r(-34, -11, 68, 22, 7, I.vg('#f6b840', '#b86a14'))
        dots(I, 0, -2, 28, 8, 12, 1.4, '#8a4a0a', .7)
        dots(I, 0, -2, 28, 8, 9, 1.2, '#ffe09a', .9, seed=3)
        if bitten:
            I.e(34, 0, 6, 9, I.rg('#fbf8f0', .4, .15))
        I.hl(-12, -6, 16, 2.5, 0, .5)


@icon('fish_fingers', 'Fish Fingers')
def ic_fish_fingers(I):
    I.shadow(rx=46)
    finger(I, 60, 46, -14)
    finger(I, 66, 70, -6)
    finger(I, 56, 94, -2, True)


def frozen_pack(I, bg, art):
    """Пакет заморозки: снежинки сверху и окно с продуктом."""
    I.shadow(rx=44)
    I.p('M24 26Q64 20 104 26L108 106Q64 114 20 106Z', I.rg(bg, .4, .3))
    I.p('M24 26Q64 20 104 26V36Q64 30 24 36Z', dk(bg, .18))
    I.e(64, 76, 36, 26, '#eef7fd')
    art(I)
    for x, y, r in ((36, 45, 6), (94, 48, 5), (66, 40, 4)):
        for a in (0, 60, 120):
            with I.at(x, y, 1, a):
                I.line(f'M0 {-r}V{r}', '#ffffff', 1.4)
    I.hl(34, 58, 6, 18, 6, .4)


def fillet(I, x, y, c, rot=0, k=1.0):
    with I.at(x, y, k, rot):
        I.p('M-30 4C-28 -12 -4 -18 18 -10Q34 -4 30 2C18 12 -6 16 -22 12Q-30 10 -30 4Z', I.rg(c, .45, .25))
        for x2 in (-16, -4, 8):
            I.line(f'M{x2} -11Q{x2 + 9} 0 {x2 + 2} 12', lt(c, .55), 1.4, .9)


@icon('frozen_fish_fillet', 'Frozen Fish Fillet')
def ic_frozen_fillet(I):
    frozen_pack(I, '#2f78c0', lambda I: (fillet(I, 60, 68, '#efe2d4', -10), fillet(I, 68, 86, '#f4e8da', 6)))


@icon('frozen_salmon', 'Frozen Salmon')
def ic_frozen_salmon(I):
    frozen_pack(I, '#1f3e6a', lambda I: (fillet(I, 60, 68, '#f2703a', -10), fillet(I, 68, 87, '#f68048', 6)))


# ---------------- консервы ----------------
def open_tin(I, body, content, round_=False):
    """Открытая банка: прямоугольная (сардины) или низкая круглая (шпроты); content(I) рисует начинку."""
    I.shadow(rx=52, cy=106)
    if round_:
        I.p('M12 68V84A52 24 0 0 0 116 84V68Z', I.cyl(body, .5, .4))
        I.e(64, 68, 52, 24, I.rg('#d8dde2', .5, .25))
        I.e(64, 69, 45, 19, '#c8901e')
    else:
        I.p('M12 54V86Q12 102 30 102H98Q116 102 116 86V54Z', I.cyl(body, .5, .4))
        I.r(12, 36, 104, 52, 18, I.rg('#d8dde2', .5, .25))
        I.r(19, 42, 90, 40, 13, '#c8901e')
    content(I)


def tin_fish(I, x, y, c, belly, k=1.0, rot=0):
    with I.at(x, y, k, rot):
        I.p('M22 0L32 -6V6Z', dk(c, .15))
        I.p('M-32 0C-24 -9 10 -9 24 0C10 9 -24 9 -32 0Z', I.vg(c, belly))
        I.c(-24, -1, 1.6, '#1b1b22')
        I.hl(-6, -3.5, 12, 1.4, 0, .6)


@icon('canned_sardines', 'Canned Sardines')
def ic_canned_sardines(I):
    def c(I):
        for i, y in enumerate((50, 62, 74)):
            tin_fish(I, 64 + (4 if i % 2 else -4), y, '#4e6a82', '#e4ecf0', 1.2, 180 if i % 2 else 0)
    open_tin(I, '#2f6fa8', c)


@icon('sprats_in_oil', 'Sprats in Oil')
def ic_sprats(I):
    def c(I):
        for y, w in ((56, .85), (65, 1.2), (74, 1.2), (82, .85)):
            tin_fish(I, 64, y, '#6a380a', '#f2a82a', w)
    open_tin(I, '#c8a040', c, True)


@icon('canned_anchovies', 'Canned Anchovies')
def ic_canned_anchovies(I):
    def c(I):
        for x in (34, 49, 64, 79, 94):
            I.line(f'M{x - 4} 48q10 8 1 15q-7 6 2 14', '#7a2a1e', 8)
            I.line(f'M{x - 4} 48q10 8 1 15q-7 6 2 14', '#d8907a', 1.6, .9)
    open_tin(I, '#c0302a', c)


def fish_can(I, label, art, band=None):
    can(I, label, art, band=band, h=(46, 102), rx=40)


def label_oval(art, bg='#fbf6ea'):
    def d(I):
        I.e(0, 0, 19, 13, bg)
        art(I)
    return d


def em_leaper(back, belly):
    def d(I):
        tin_fish(I, 0, 0, back, belly, .5, -14)
    return d


@icon('canned_salmon', 'Canned Salmon')
def ic_canned_salmon(I):
    def art(I):
        I.p('M-13 5C-12 -9 10 -11 13 -2C9 8 -4 11 -13 5Z', I.rg('#f2602a', .45, .3))
        I.line('M-7 3Q-2 -3 6 -6M-3 6Q3 1 10 -2', '#fbc4a8', 1.2)
    fish_can(I, '#c8202c', label_oval(art), '#1f3e6a')


@icon('canned_pink_salmon', 'Canned Pink Salmon')
def ic_canned_pink(I):
    def art(I):
        with I.at(0, 0, .3):
            I.p('M30 2L46 -12Q40 2 46 16Z', '#5a6a62')
            I.p('M-46 6C-32 -2 -24 -30 4 -24C18 -16 28 -6 34 2C14 18 -22 22 -46 6Z', I.vg('#4a6a5a', '#f0a8a0'))
            I.c(-32, 0, 4, '#14141c')
    fish_can(I, '#f2909a', label_oval(art), '#2f6a52')


@icon('canned_mackerel', 'Canned Mackerel')
def ic_canned_mackerel(I):
    def art(I):
        tin_fish(I, 0, 0, '#1f6a6a', '#e8f0ee', .5)
        for x in (-5, 0, 5, 10):
            I.line(f'M{x} -4l2 4', '#0e2e2e', 1.2)
    fish_can(I, '#176a78', label_oval(art), '#f2c43a')


@icon('tuna_in_water', 'Tuna in Water')
def ic_tuna_water(I):
    def art(I):
        with I.at(-4, 0, .8):
            tin_fish(I, 0, 0, '#24407a', '#c8d8ea', .55)
        with I.at(12, 2, .6):
            em_drop('#3aa8e8')(I)
    fish_can(I, '#8ad0f0', label_oval(art, '#ffffff'), '#ffffff')


@icon('canned_cod_liver', 'Canned Cod Liver')
def ic_cod_liver(I):
    open_tin(I, '#2a5a3a', lambda I: [
        (I.p(f'M{x - 22} {y}C{x - 22} {y - 13} {x - 4} {y - 14} {x + 4} {y - 9}C{x + 18} {y - 14} {x + 26} {y - 2} {x + 18} {y + 6}'
             f'C{x + 6} {y + 13} {x - 22} {y + 12} {x - 22} {y}Z', I.rg('#e8b088', .55, .25)),
         I.hl(x - 8, y - 6, 8, 3, -10, .7)) for x, y in ((48, 58), (82, 72), (46, 78))], True)


# ---------------- икра ----------------
def roe_dish(I, c, bowl, r=4.2, n=40, op=None):
    I.shadow(rx=48, cy=108)
    I.p('M14 70H114Q110 104 82 110H46Q18 104 14 70Z', I.cyl(bowl, .45, .35))
    I.e(64, 70, 50, 17, dk(bowl, .25))
    I.p('M20 70C26 46 46 40 64 40C82 40 102 46 108 70C94 82 34 82 20 70Z', dk(c, .2))
    pts = []
    for i in range(n):
        a, t = i * 2.39996, math.sqrt((i + .5) / n)
        pts.append((64 + math.cos(a) * 40 * t, 66 + math.sin(a) * 12 * t - (1 - t * t) * 17))
    for x, y in sorted(pts, key=lambda p: p[1]):
        I.c(x, y, r, I.rg(c, .55, .3))
        I.c(x - r * .35, y - r * .35, r * .25, '#fff', .8)


icon('red_caviar', 'Red Caviar')(lambda I: roe_dish(I, '#f2481a', '#d8e8f0', 5.4, 34))
icon('tobiko', 'Tobiko')(lambda I: roe_dish(I, '#ff7a0a', '#1f2430', 3.5, 40))


@icon('fish_roe', 'Fish Roe')
def ic_fish_roe(I):  # цельные ястыки
    plate(I, '#e8eef0')
    for x, y, r in ((54, 66, -18), (74, 82, -8)):
        with I.at(x, y, 1, r):
            I.p('M-38 2C-36 -14 -6 -18 20 -12C34 -8 40 0 36 6C26 16 -14 16 -30 10Q-38 8 -38 2Z', I.rg('#f2a85a', .45, .3))
            I.line('M-30 0Q0 -6 32 0', '#c8602a', 1.2, .8)
            dots(I, 0, 2, 28, 8, 24, 1.1, '#fbd49a', .9)
            I.hl(-10, -8, 16, 3, -6, .6)


@icon('mentaiko', 'Mentaiko')
def ic_mentaiko(I):
    plate(I, '#2a2e38')
    for x, y, r in ((54, 64, -22), (74, 82, -10)):
        with I.at(x, y, 1, r):
            I.p('M-38 2C-36 -14 -6 -18 20 -12C34 -8 40 0 36 6C26 16 -14 16 -30 10Q-38 8 -38 2Z', I.rg('#e0382a', .45, .3))
            dots(I, 0, 0, 28, 9, 16, 1.4, '#7a0e0a', .9)
            dots(I, 2, -2, 26, 7, 7, 1.2, '#ffb090', .9, seed=4)
            I.hl(-10, -8, 16, 3, -6, .6)
    leaf(I, 90, 98, .9, -26, '#3f9a3a')


@icon('bonito_flakes', 'Bonito Flakes')
def ic_bonito(I):
    I.shadow(rx=46, cy=108)
    I.p('M18 80H110Q108 106 82 112H46Q20 106 18 80Z', I.cyl('#2a2420', .35, .3))
    I.e(64, 80, 46, 11, '#1a1612')
    for i in range(18):
        a, t = i * 2.39996, math.sqrt((i + .5) / 18)
        x, y = 64 + math.cos(a) * 34 * t, 76 + math.sin(a) * 8 * t - (1 - t) * 34
        with I.at(x, y, 1, (i * 71) % 180 - 90):
            I.p('M-13 0C-8 -9 2 -7 4 -3C8 -9 14 -3 12 1C6 7 2 2 -3 5C-9 7 -12 4 -13 0Z',
                ('#f6d0a8', '#e8a878', '#fbe4c8', '#d88c60')[i % 4])
            I.line('M-9 0Q0 -3 9 -1', '#b86a42', .7, .7)
