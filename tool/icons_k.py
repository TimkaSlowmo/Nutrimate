"""Иконки: сыры (форма, корка, дырки), яйца и жиры, колбасы и мясные продукты."""
import math
from iconlib import *  # noqa: F401,F403
from icons_b import dots, leaf
from icons_c import wedge
from icons_j import plate


def block(I, x, y, w, h, d, c, rind=None):
    """Брусок 3/4: x,y — левый нижний угол передней грани; d — глубина."""
    r = rind or c
    I.p(f'M{x} {y - h}L{x + d} {y - h - d * .6}H{x + w + d}L{x + w} {y - h}Z', I.rg(lt(r, .18), .35, .1))
    I.p(f'M{x} {y - h}H{x + w}V{y}H{x}Z', I.vg(c, dk(c, .1)))
    I.p(f'M{x + w} {y - h}L{x + w + d} {y - h - d * .6}V{y - d * .6}L{x + w} {y}Z', dk(r, .15))


def holes(I, pts, c):
    for x, y, r in pts:
        I.e(x, y, r, r * .85, dk(c, .2))
        I.e(x + .5, y + .8, r * .75, r * .62, dk(c, .3))


def wheel(I, rind, paste, y=62, h=24, rx=50, cut=True, deco=None):
    """Круглая головка с вырезанным сектором."""
    I.shadow(rx=rx + 2, cy=y + h + 22)
    I.p(f'M{64 - rx} {y}V{y + h}C{64 - rx} {y + h + 12} {64 - rx / 2} {y + h + 19} 64 {y + h + 19}'
        f'C{64 + rx / 2} {y + h + 19} {64 + rx} {y + h + 12} {64 + rx} {y + h}V{y}Z', I.cyl(rind, .35, .35))
    I.e(64, y, rx, 18, I.rg(lt(rind, .08), .35, .25))
    if deco: deco(I)
    if cut:
        I.p(f'M64 {y}L{64 + rx - 14} {y - 12}Q{64 + rx - 2} {y - 6} {64 + rx} {y}V{y + h}Q{64 + rx - 3} {y + h + 6} {64 + rx - 8} {y + h + 8}L64 {y + h}Z', paste)
        I.p(f'M64 {y}L{64 + rx - 14} {y - 12}Q{64 + rx - 2} {y - 6} {64 + rx} {y}L{64 + 8} {y + 5}Z', lt(paste, .25))
        I.p(f'M64 {y}V{y + h}L{64 + rx - 8} {y + h + 8}V{y + 10}Z', I.vg(paste, dk(paste, .1)))
    I.hl(40, y - 6, 14, 4, -8, .55)


@icon('gruyere', 'Gruyere')
def ic_gruyere(I):
    wedge(I, '#f2d078', '#8a5a2a')
    holes(I, [(40, 90, 2.4), (62, 82, 3), (88, 78, 2.2), (100, 80, 2.8), (54, 95, 1.8)], '#f2d078')
    dots(I, 80, 48, 20, 6, 14, 1.4, '#a8743a', .8)


@icon('manchego', 'Manchego')
def ic_manchego(I):
    wedge(I, '#f4e2a8', '#4a3418')
    for i in range(10):
        x = 22 + i * 9.4
        I.line(f'M{f(x)} {f(104 - i * 1.9)}l5 -9l4 7', '#2e2010', 2.2, .9)
    holes(I, [(44, 86, 1.4), (66, 82, 1.2), (84, 74, 1.5), (58, 90, 1)], '#f4e2a8')


@icon('pecorino', 'Pecorino')
def ic_pecorino(I):
    wheel(I, '#26222a', '#f6ecc8', y=56, h=30, rx=46)
    dots(I, 92, 80, 12, 10, 8, 1, '#c8b880', .9)


@icon('edam', 'Edam')
def ic_edam(I):
    I.shadow(rx=46)
    I.c(52, 66, 38, I.rg('#d81e24', .45, .4))
    I.hl(38, 46, 14, 9)
    I.p('M70 108L72 68L110 56Q116 84 100 100Q88 110 70 108Z', '#c01a20')
    I.p('M74 104L76 71L106 61Q110 84 97 96Q88 105 74 104Z', I.rg('#f8d870', .4, .15))
    holes(I, [(86, 80, 1.8), (96, 90, 1.4), (84, 96, 1.2)], '#f8d870')


@icon('mimolette', 'Mimolette')
def ic_mimolette(I):
    I.shadow(rx=46)
    I.c(50, 66, 38, I.rg('#b08858', .3, .35))
    dots(I, 50, 66, 33, 33, 22, 2.2, '#8a6438', .8)
    dots(I, 50, 66, 31, 31, 12, 1.2, '#d8b888', .9, seed=3)
    I.p('M66 108Q58 80 72 54Q96 46 112 66Q118 94 96 106Q82 112 66 108Z', '#a87a4a')
    I.p('M70 104Q64 80 76 58Q96 52 108 69Q112 91 94 102Q82 107 70 104Z', I.rg('#fb7a0a', .4, .3))
    I.hl(34, 44, 12, 8, -35, .45)


@icon('stilton', 'Stilton')
def ic_stilton(I):
    I.shadow(rx=40)
    I.p('M28 44V96C28 106 44 112 64 112C84 112 100 106 100 96V44Z', I.cyl('#b89a68', .3, .35))
    dots(I, 64, 80, 32, 26, 20, 1.6, '#8a6a3a', .6)
    I.e(64, 44, 36, 13, I.rg('#f4ecc8', .35, .2))
    for x, y, a, b in ((46, 42, 8, -3), (62, 38, 6, 4), (76, 46, 10, -2), (54, 50, 9, 1), (82, 40, 6, 3), (66, 50, 4, -5)):
        I.line(f'M{x} {y}l{a / 2} {b}l{a / 2} {-b / 2}', '#3a6a78', 2.4, .9)
    I.hl(46, 38, 12, 3, -8, .5)


@icon('roquefort', 'Roquefort')
def ic_roquefort(I):
    I.shadow(rx=48)
    I.p('M12 92L36 76L116 84L94 108Z', I.vg('#e8eef2', '#9aa4b0'))
    block(I, 22, 96, 66, 36, 22, '#f8f6ea')
    for x, y in ((32, 68), (50, 76), (70, 66), (42, 88), (64, 90), (80, 82), (56, 62), (96, 66), (48, 52), (80, 51)):
        I.p(f'M{x - 4} {y}q2 -5 6 -2q5 1 2 4q-2 4 -5 1q-4 1 -3 -3Z', '#3a7a6a', .92)
    I.hl(46, 54, 14, 3, 0, .6)


@icon('havarti', 'Havarti')
def ic_havarti(I):
    I.shadow(rx=50)
    block(I, 14, 106, 76, 40, 24, '#fae8a0')
    holes(I, [(26, 78, 2), (40, 92, 2.6), (56, 76, 1.6), (70, 96, 2), (78, 78, 2.4), (30, 98, 1.4), (62, 88, 1.2), (48, 82, 1.1)], '#fae8a0')
    I.p('M98 60L108 54V88L98 94Z', '#e8d080', .6)
    I.hl(42, 56, 18, 3, 0, .6)


@icon('jarlsberg', 'Jarlsberg')
def ic_jarlsberg(I):
    wedge(I, '#f7d66a', '#f2b81a')
    holes(I, [(36, 92, 5), (60, 86, 7), (88, 76, 6), (104, 80, 3.5)], '#f7d66a')
    I.p('M68 38Q92 40 112 54V60Q92 46 68 44Z', '#d8282a')


@icon('fontina', 'Fontina')
def ic_fontina(I):
    wheel(I, '#b8742a', '#f6dc80', y=64, h=20, rx=52)
    holes(I, [(90, 80, 1.8), (104, 74, 1.4), (82, 90, 1.5)], '#f6dc80')
    I.add('<ellipse cx="46" cy="62" rx="17" ry="7" fill="none" stroke="#f2e0b8" stroke-width="2"/>')


@icon('taleggio', 'Taleggio')
def ic_taleggio(I):
    I.shadow(rx=50)
    block(I, 16, 106, 74, 30, 24, '#f4e4b0', '#e0905a')
    I.p('M16 76H90V84Q70 90 54 83Q34 92 16 84Z', '#d8804a')
    dots(I, 62, 68, 40, 6, 16, 1.6, '#f8d8b8', .85)
    dots(I, 62, 68, 38, 6, 8, 1.4, '#8a7a5a', .7, seed=4)


@icon('raclette', 'Raclette Cheese')
def ic_raclette(I):
    I.shadow(rx=50)
    I.p('M14 62C14 36 38 24 66 24C94 24 116 36 116 62Z', I.rg('#c87a2a', .4, .35))
    I.p('M14 62H116V80H14Z', I.vg('#f8d870', '#f2c84a'))
    I.p('M14 62H116', 'none')
    I.p('M14 70Q22 72 24 88Q28 98 33 88Q34 76 44 80Q52 84 54 100Q60 110 66 100Q66 84 76 80Q86 78 90 92Q94 100 98 92Q100 74 116 70V80Q70 86 14 80Z', I.rg('#fbdc6a', .45, .2))
    I.e(40, 112, 16, 3, '#f8d870', .7)
    I.hl(46, 38, 18, 6, -15, .6)


@icon('provolone', 'Provolone')
def ic_provolone(I):
    I.shadow(rx=50)
    with I.at(64, 66, 1, -20):
        d = 'M-48 0C-48 -26 -30 -26 0 -24C30 -22 48 -22 48 0C48 22 30 22 0 24C-30 26 -48 26 -48 0Z'
        I.p(d, I.rg('#f2c04a', .45, .35))
        with I.clip(d):
            for x in (-22, 6, 30):
                I.line(f'M{x} -30Q{x + 8} 0 {x} 30', '#f4ecd8', 2.6)
        I.line('M48 0q8 -2 12 -10', '#f4ecd8', 3)
        I.hl(-22, -12, 16, 4, -6, .65)


@icon('scamorza', 'Scamorza')
def ic_scamorza(I):
    I.shadow(rx=40)
    I.line('M64 24Q80 2 96 12', '#d8c8a0', 3)
    I.p('M64 28C74 28 78 36 72 42C94 52 104 68 100 86C96 104 80 112 62 112C42 112 28 102 28 84C28 66 40 50 56 42C50 36 54 28 64 28Z', I.rg('#e0a850', .55, .35))
    I.p('M31 94Q62 108 98 90C92 106 78 112 62 112C46 112 36 106 31 94Z', '#a86a24', .8)
    I.line('M54 42Q64 47 74 42', '#f6eeda', 4.5)
    I.hl(46, 66, 10, 13, 30, .6)


@icon('smoked_cheese', 'Smoked Cheese')
def ic_smoked_cheese(I):  # копчёная «колбаска»
    I.shadow(rx=50)
    with I.at(58, 60, 1, -18):
        I.r(-46, -20, 82, 40, 19, I.vg('#c8842a', '#6a3a0e'))
        I.hl(-16, -11, 26, 4, 0, .5)
    with I.at(88, 86, 1, -10):
        I.e(0, 0, 25, 21, '#8a4e16')
        I.e(1, 0, 21, 17, I.rg('#f8dc94', .4, .2))
        holes(I, [(-7, -4, 1.6), (8, 5, 2), (2, -8, 1)], '#f8dc94')


@icon('cheese_slices', 'Cheese Slices')
def ic_cheese_slices(I):
    I.shadow(rx=50)
    for i, y in enumerate((88, 78, 68, 58)):
        dx = (6, -5, 4, -3)[i]
        c = '#f8d054'
        I.p(f'M{14 + dx} {y}L{58 + dx} {y - 22}L{114 + dx} {y - 4}L{68 + dx} {y + 20}Z', I.rg(c, .4, .15))
        I.p(f'M{14 + dx} {y}L{68 + dx} {y + 20}L{114 + dx} {y - 4}V{y}L{68 + dx} {y + 25}L{14 + dx} {y + 4}Z', '#d89a1e')
    holes(I, [(46, 54, 4), (76, 62, 5), (60, 46, 2.5), (84, 50, 2.5)], '#f8d054')


@icon('american_cheese', 'American Cheese')
def ic_american(I):  # оранжевый ломтик в плёнке
    I.shadow(rx=50)
    I.p('M8 74L58 40L120 58L70 98Z', '#eef6fb', .55)
    I.p('M20 72L58 46L108 60L70 90Z', I.rg('#ff9a12', .35, .2))
    I.p('M20 72L70 90L108 60V66L70 97L20 78Z', '#d8700a')
    I.p('M78 83Q94 86 108 60L96 82Q90 100 78 94Z', '#ffb02a')
    I.line('M8 74L70 98L120 58', '#ffffff', 2, .8)
    I.p('M30 66L58 48L70 52L40 72Z', '#ffffff', .3)


@icon('grated_cheese', 'Grated Cheese')
def ic_grated(I):
    I.shadow(rx=50)
    for i in range(42):
        a, t = i * 2.39996, math.sqrt((i + .5) / 42)
        x, y = 64 + math.cos(a) * 44 * t, 94 + math.sin(a) * 15 * t - (1 - t) * 42
        dx, dy = 9 * math.cos(i * 1.7), 5 * math.sin(i * 2.3)
        I.line(f'M{f(x - dx)} {f(y - dy)}q{f(dx + 3)} {f(dy - 6)} {f(2 * dx)} {f(2 * dy)}', ('#fbd23a', '#f2b81e', '#fde27a')[i % 3], 3.8)


def crumbs(I, c, n, cx=64, cy=90, rx=40, ry=13, h=30, s=8):
    pts = []
    for i in range(n):
        a, t = i * 2.39996, math.sqrt((i + .5) / n)
        pts.append((cx + math.cos(a) * rx * t, cy + math.sin(a) * ry * t - (1 - t) * h, i))
    for x, y, i in sorted(pts, key=lambda p: p[1]):
        k = s * (.75 + (i % 4) * .15)
        I.p(f'M{f(x - k)} {f(y - k * .2)}L{f(x - k * .2)} {f(y - k * .8)}L{f(x + k * .8)} {f(y - k * .3)}L{f(x + k * .5)} {f(y + k * .6)}L{f(x - k * .5)} {f(y + k * .5)}Z',
            I.rg(c, .5, .22))


@icon('cheese_curds', 'Cheese Curds')
def ic_curds(I):
    I.shadow(rx=50)
    for x, y, r in ((46, 52, 20), (78, 50, -30), (32, 74, -15), (64, 70, 40), (96, 72, 10), (46, 92, 25), (80, 92, -20)):
        with I.at(x, y, 1, r):
            I.p('M-18 -4C-18 -14 -6 -12 -2 -10C6 -16 20 -10 17 0C22 10 8 15 0 10C-10 16 -22 8 -18 -4Z', I.rg('#f8d878', .55, .22))
            I.line('M-8 2q6 -6 12 -1', '#d8ac4a', 1.2, .6)


@icon('cotija', 'Cotija Cheese')
def ic_cotija(I):
    I.shadow(rx=50)
    block(I, 20, 82, 48, 30, 18, '#f6f0da')
    dots(I, 44, 66, 20, 12, 10, 1.4, '#d8ccaa', .8)
    crumbs(I, '#f4ecd0', 18, 84, 96, 30, 10, 18, 7)


@icon('queso_fresco', 'Queso Fresco')
def ic_queso_fresco(I):
    plate(I, '#2f8a7a')
    I.p('M24 62V80C24 90 42 96 64 96C86 96 104 90 104 80V62Z', I.cyl('#fbfaf2', .3, .15))
    I.e(64, 62, 40, 15, I.rg('#ffffff', .2, .1))
    I.p('M72 76L104 66V82Q96 94 76 96Z', '#eee9da')
    crumbs(I, '#fbf9f0', 7, 92, 100, 18, 6, 8, 5)
    leaf(I, 40, 58, 1.1, -20, '#3f9a3a')
    I.c(66, 60, 3, '#d8342a'); I.c(76, 56, 2.4, '#d8342a')


@icon('suluguni', 'Suluguni', 'Sulguni')
def ic_suluguni(I):
    I.shadow(rx=50)
    I.p('M14 62V80C14 94 36 104 64 104C92 104 114 94 114 80V62Z', I.cyl('#f4e6bc', .4, .25))
    I.e(64, 62, 50, 20, I.rg('#fbf2d4', .35, .2))
    I.add('<ellipse cx="64" cy="62" rx="32" ry="11" fill="none" stroke="#e8d49c" stroke-width="2"/>')
    I.p('M64 62L96 78Q110 70 114 62V80Q110 90 96 96L64 82Z', '#ecd9a4')
    for y in (72, 80):
        I.line(f'M68 {y}L96 {y + 14}', '#fbf4dc', 2)
    I.hl(40, 54, 14, 4, -8, .6)


@icon('stracciatella', 'Stracciatella')
def ic_stracciatella(I):
    I.shadow(rx=50, cy=108)
    I.p('M14 68H114Q110 102 82 110H46Q18 102 14 68Z', I.cyl('#2f6fa8', .45, .35))
    I.e(64, 68, 50, 18, '#1f5488')
    I.p('M20 68C24 48 46 44 64 44C82 44 104 50 108 68C94 80 34 80 20 68Z', I.rg('#fffdf4', .2, .12))
    for d in ('M30 66q8 -14 22 -6t18 -8', 'M46 74q10 -10 22 -2t24 -8', 'M38 56q14 -10 26 0q10 8 26 2'):
        I.line(d, '#e8dfc4', 3.4, .9)
        I.line(d, '#ffffff', 1.4)
    dots(I, 66, 58, 22, 7, 8, 1.1, '#6a7a2a')


@icon('mac_and_cheese', 'Mac and Cheese')
def ic_mac(I):
    I.shadow(rx=50, cy=108)
    I.p('M14 68H114Q110 102 82 110H46Q18 102 14 68Z', I.cyl('#d8302a', .4, .35))
    I.e(64, 68, 50, 18, '#9a1e1a')
    I.e(64, 66, 44, 15, '#f2a416')
    for i in range(17):
        a, t = i * 2.39996, math.sqrt((i + .5) / 17)
        x, y = 64 + math.cos(a) * 36 * t, 64 + math.sin(a) * 11 * t - (1 - t) * 16
        with I.at(x, y, 1, (i * 61) % 360):
            I.line('M-7 4C-8 -8 8 -8 7 4', '#fbc42a', 6.5)
            I.line('M-6 1C-6 -6 4 -7 5 -2', '#ffe27a', 1.6)


@icon('syrniki', 'Syrniki')
def ic_syrniki(I):
    plate(I, '#e8eef4')
    for x, y, k in ((44, 78, 1), (82, 76, 1), (62, 90, 1.05)):
        with I.at(x, y, k):
            I.p('M-24 -8V2C-24 10 -12 14 0 14C12 14 24 10 24 2V-8Z', I.cyl('#d8942a', .4, .3))
            I.e(0, -8, 24, 10, I.rg('#f2b240', .45, .3))
            I.e(2, -9, 12, 4.5, '#b8641a', .6)
    I.p('M50 74C52 62 74 62 76 74C80 80 70 84 66 80C62 86 52 82 50 74Z', I.rg('#fffdf6', .2, .12))
    I.c(64, 66, 5.5, I.rg('#d81e3a', .5, .35))
    leaf(I, 68, 63, .75, -25, '#3f9a3a')


# ======================= яйца и жиры =======================
def egg(I, x, y, rx, c, rot=0):
    ry = rx * 1.3
    with I.at(x, y, 1, rot):
        I.p(f'M0 {f(-ry)}C{f(rx * .65)} {f(-ry)} {rx} {f(-ry * .25)} {rx} {f(ry * .2)}C{rx} {f(ry * .7)} {f(rx * .55)} {f(ry)} 0 {f(ry)}'
            f'C{f(-rx * .55)} {f(ry)} {-rx} {f(ry * .7)} {-rx} {f(ry * .2)}C{-rx} {f(-ry * .25)} {f(-rx * .65)} {f(-ry)} 0 {f(-ry)}Z', I.rg(c, .5, .28))
        I.hl(-rx * .35, -ry * .45, rx * .25, ry * .22, 25, .8)


@icon('quail_eggs', 'Quail Eggs')
def ic_quail_eggs(I):
    I.shadow(rx=46)
    for i, (x, y, r) in enumerate(((46, 52, -18), (84, 56, 22), (34, 86, -35), (68, 82, 8), (98, 88, 40))):
        egg(I, x, y, 15, '#e8dcc0', r)
        with I.at(x, y, 1, r):
            dots(I, 1, 3, 11, 14, 6, 2.5, '#5a3a22', .85, seed=i * 2)
            dots(I, -1, -2, 10, 13, 4, 1.2, '#3a2414', .9, seed=i + 7)


@icon('duck_eggs', 'Duck Eggs')
def ic_duck_eggs(I):
    I.shadow(rx=46)
    egg(I, 86, 66, 25, '#b8dcc8', 18)
    egg(I, 46, 74, 28, '#c6e6d6', -14)


@icon('goose_eggs', 'Goose Eggs')
def ic_goose_eggs(I):  # одно крупное белое в соломе
    I.shadow(rx=50)
    for i in range(22):
        a = i * 2.39996
        x, y = 64 + math.cos(a) * 34, 96 + math.sin(a) * 9
        I.line(f'M{f(x - 14)} {f(y + 5 * math.sin(i))}q14 -8 28 {f(-5 * math.sin(i))}', ('#e8c460', '#c89a34', '#f6dc8a')[i % 3], 2.4)
    egg(I, 64, 58, 33, '#f6f4ea', -6)
    for i in range(7):
        I.line(f'M{24 + i * 11} {104 - (i % 2) * 3}q8 -10 20 -7', ('#e8c460', '#c89a34')[i % 2], 2.4)


@icon('egg_whites', 'Egg Whites')
def ic_egg_whites(I):
    I.shadow(rx=46, cy=108)
    I.p('M18 62H110Q108 102 82 110H46Q20 102 18 62Z', I.cyl('#d8eef4', .55, .2), .75)
    I.e(64, 62, 46, 15, '#c0dce6', .8)
    I.e(64, 66, 40, 12, I.rg('#f4fbfc', .3, .12))
    for x, y, r in ((46, 64, 5), (74, 70, 3.5), (82, 62, 6), (58, 70, 2.5)):
        I.c(x, y, r, '#ffffff', .85)
    for x, y, r in ((46, 30, -35), (86, 28, 40)):
        with I.at(x, y, 1, r):
            I.p('M-16 0C-14 16 14 16 16 0L10 4L5 -3L0 3L-6 -4L-10 3Z', I.rg('#e8b888', .45, .3))
    I.line('M62 36q4 10 0 22', '#eef8fa', 5, .9)


def butter_stick(I, c, wrap, emblem=None):
    I.shadow(rx=50)
    block(I, 20, 104, 68, 34, 24, wrap)
    I.p('M20 70L44 55.6H70L46 70Z', I.rg(c, .35, .1))
    I.p('M20 70H46V104H20Z', I.vg(c, dk(c, .1)))
    I.p('M46 70H52L48 78Z', wrap)
    if emblem:
        with I.at(67, 87, 1.25): emblem(I)


@icon('margarine', 'Margarine')
def ic_margarine(I):
    def em(I):
        for a in range(0, 360, 45):
            with I.at(0, 0, 1, a): I.e(0, -8, 2.6, 4.5, '#3f9a3a')
        I.c(0, 0, 5.5, I.rg('#f8c81a', .5, .3))
    I.shadow(rx=50)
    I.p('M14 62H114L104 104Q102 110 94 110H34Q26 110 24 104Z', I.cyl('#f2c41a', .45, .3))
    I.e(64, 62, 50, 14, I.rg('#fbfaf0', .3, .15))
    I.e(64, 63, 43, 10, '#fbe89a')
    I.line('M40 64q14 -10 24 0q10 8 24 -3', '#fdf4c4', 4)
    with I.at(64, 89, 1.1): em(I)


@icon('ghee', 'Ghee')
def ic_ghee(I):
    def em(I):
        I.p('M-10 -2C-10 8 10 8 10 -2Z', I.rg('#a8642a', .45, .3))
        I.e(0, -2, 10, 3, '#fbd23a')
    jar(I, '#f6b81a', '#b87a2a', '#fbf3dc', em)


@icon('salted_butter', 'Salted Butter')
def ic_salted_butter(I):
    def em(I):
        for x, y in ((-6, 3), (5, 5), (0, -6)):
            I.p(f'M{x - 5} {y}L{x} {y - 5}L{x + 5} {y}L{x} {y + 5}Z', '#ffffff')
            I.p(f'M{x} {y - 5}L{x + 5} {y}L{x} {y + 5}Z', '#d0e4f2')
    butter_stick(I, '#fbdc6a', '#2f6fc0', em)


@icon('lard', 'Lard')
def ic_lard(I):
    def em(I):
        I.p('M-11 2C-12 -6 -4 -9 2 -7C8 -10 13 -4 11 2C10 8 4 7 0 5C-5 9 -10 7 -11 2Z', I.rg('#f0a0a8', .45, .3))
        I.c(8, -1, 3.5, '#e88890')
        I.c(7, -2, .8, '#2a1a1a')
    jar(I, '#fbf7ec', '#8a9098', '#c83a3a', em)


@icon('shortening', 'Shortening')
def ic_shortening(I):
    def em(I):
        I.p('M-9 6C-9 -6 -2 -4 0 -10C4 -4 11 -3 9 5C7 10 -7 10 -9 6Z', I.rg('#ffffff', .2, .15))
    can(I, '#1f6a9a', em, band='#d8302c', h=(34, 104), rx=34)


# ======================= колбасы и мясные продукты =======================
def log(I, c, rot=-18, ry=17, x=56, y=58, casing=None, ties=False):
    """Батон колбасы по диагонали (без среза)."""
    with I.at(x, y, 1, rot):
        I.r(-46, -ry, 86, ry * 2, ry * .9, I.vg(c, dk(c, .35)))
        if ties:
            I.line('M-46 0l-8 -5M-46 0l-8 4', '#e8d8b0', 2.5)
        I.hl(-16, -ry * .55, 24, 3.5, 0, .5)


def slice_(I, cx, cy, rx, ry, rim, meat, fat=None, n=0, r=3, extra=None):
    I.e(cx, cy + 2, rx, ry, dk(rim, .25))
    I.e(cx, cy, rx, ry, rim)
    I.e(cx, cy, rx - 3, ry - 3, I.rg(meat, .35, .22))
    for i in range(n):
        a, t = i * 2.39996, math.sqrt((i + .5) / n)
        x, y = cx + math.cos(a) * (rx - 7) * t, cy + math.sin(a) * (ry - 7) * t
        I.e(x, y, r * (1 - (i % 3) * .2), r * (.8 - (i % 2) * .2), fat, rot=(i * 47) % 180)
    if extra: extra(I)


@icon('salami', 'Salami')
def ic_salami(I):
    I.shadow(rx=50)
    log(I, '#d8cfc0', ties=True)
    dots(I, 48, 54, 30, 12, 14, 1.3, '#a89a8a', .8)
    slice_(I, 82, 78, 28, 30, '#e8ded0', '#a8202a', '#fbf1ea', 15, 3.4)


@icon('pepperoni', 'Pepperoni')
def ic_pepperoni(I):
    I.shadow(rx=50)
    log(I, '#a8221a', -24, 13, 52, 44)
    for cx, cy in ((42, 80), (66, 90), (90, 76)):
        slice_(I, cx, cy, 24, 19, '#8a160e', '#e0442a', '#fba87a', 9, 2.4)
        dots(I, cx, cy, 16, 11, 6, 1, '#7a100a', .8, seed=cx)


@icon('boiled_sausage', 'Boiled Sausage')
def ic_boiled_sausage(I):
    I.shadow(rx=50)
    log(I, '#e8808a', -16, 22, 56, 58)
    slice_(I, 84, 78, 28, 30, '#d86a78', '#f6b0b4', '#fbd8d6', 5, 2.4)


@icon('doktorskaya', 'Doktorskaya Sausage')
def ic_doktorskaya(I):
    I.shadow(rx=50)
    log(I, '#e8d4b0', -16, 21, 56, 58)
    with I.at(56, 58, 1, -16):
        I.r(-26, -21, 34, 42, 2, I.vg('#2f8a4a', '#175228'))
        I.e(-9, 0, 12, 11, '#fbf4e4')
        for y, w in ((-4, 12), (1, 16), (6, 9)):
            I.line(f'M{-9 - w / 2} {y}h{w}', '#2f6a3a', 2)
    slice_(I, 86, 78, 27, 29, '#e8d4b0', '#f6b6b0')


@icon('cervelat', 'Cervelat')
def ic_cervelat(I):
    I.shadow(rx=50)
    log(I, '#7a2e14', -16, 17, 56, 58, ties=True)
    with I.at(56, 58, 1, -16):
        for x in (-30, -14, 2):
            I.line(f'M{x} -17q5 17 0 33', '#e8c890', 2, .8)
    slice_(I, 84, 78, 27, 29, '#5a1e0c', '#8a2a1e', '#f2c8b0', 28, 1.8)


@icon('chorizo', 'Chorizo')
def ic_chorizo(I):
    I.shadow(rx=50)
    for x, y, r in ((52, 46, -14), (66, 70, 8), (56, 94, -10)):
        with I.at(x, y, 1, r):
            I.p('M-38 -4C-30 -18 28 -18 38 -4C44 6 36 14 28 10C10 2 -12 2 -28 10C-38 15 -44 5 -38 -4Z', I.rg('#c0281a', .45, .35))
            dots(I, 0, -5, 30, 5, 14, 1.4, '#f2a060', .8)
            I.line('M-39 0l-7 4M39 0l7 4', '#d8c090', 2.4)
            I.hl(-8, -9, 18, 2.4, 0, .6)


def grill(I, xs, c='#5a2a0e'):
    for x in xs:
        I.line(f'M{x} -7l8 14', c, 3, .75)


@icon('bratwurst', 'Bratwurst')
def ic_bratwurst(I):
    plate(I, '#3a4452')
    for x, y, r in ((60, 66, -14), (66, 88, -8)):
        with I.at(x, y, 1, r):
            I.r(-40, -11, 80, 22, 11, I.vg('#f2c890', '#b8742a'))
            grill(I, (-26, -8, 10, 28))
            I.hl(-8, -6, 24, 2.5, 0, .55)
    I.p('M88 46q14 -8 20 4q-8 12 -22 4Z', I.rg('#f2c81a', .45, .25))


@icon('frankfurters', 'Frankfurters')
def ic_frankfurters(I):  # в вакуумной пачке
    I.shadow(rx=50)
    I.p('M16 36Q64 28 112 36L116 100Q64 112 12 100Z', I.rg('#dfeaf2', .5, .15), .75)
    for x in (30, 47, 64, 81, 98):
        I.r(x - 7.5, 44, 15, 58, 7.5, I.cyl('#d85a36', .45, .35))
    I.p('M14 62L114 62L114.5 84L13.5 84Z', I.cyl('#c8202a', .3, .25))
    I.e(64, 73, 20, 8, '#fbe8b0')
    I.r(52, 70, 24, 6, 3, '#d85a36')
    I.line('M22 40l6 18M104 42l-2 14', '#ffffff', 3, .6)


@icon('smoked_sausage', 'Smoked Sausage')
def ic_smoked_sausage(I):  # кольцо
    I.shadow(rx=50)
    d = 'M52 38C26 42 18 62 24 78C32 98 62 106 86 96C108 86 114 60 96 46C88 40 80 38 74 40'
    I.line(d, '#5a220a', 22)
    I.line(d, I.rg('#9a461a', .45, .35), 17)
    I.line('M34 62C38 50 46 46 56 45', '#f2b070', 3.5, .75)
    I.line('M50 38l-7 -8M75 40l6 -10', '#e8d8b0', 3)
    I.line('M43 30Q62 18 81 30', '#e8d8b0', 1.6)


@icon('kielbasa', 'Kielbasa')
def ic_kielbasa(I):  # подкова с половинкой среза
    I.shadow(rx=50)
    d = 'M28 96C14 60 36 34 64 34C92 34 114 58 100 94'
    I.line(d, '#8a3014', 25)
    I.line(d, '#c05a2a', 20)
    I.line('M28 72C30 52 44 41 60 40', '#f4a878', 4, .8)
    slice_(I, 100, 95, 13, 12, '#a8421c', '#e89080', '#fbe0d4', 5, 2)
    I.line('M27 98l-3 10', '#e8d8b0', 3)


@icon('prosciutto', 'Prosciutto')
def ic_prosciutto(I):
    plate(I, '#e8e2d6')
    for x, y, r in ((42, 74, -20), (84, 70, 25), (62, 88, 0)):
        with I.at(x, y, 1, r):
            d = 'M-28 4C-30 -14 -14 -22 -6 -12C2 -26 22 -20 20 -6C34 -4 28 14 12 10C6 18 -22 20 -28 4Z'
            I.p(d, I.rg('#d8505a', .45, .2))
            I.line('M-25 1C-26 -12 -14 -18 -7 -10C0 -22 18 -18 18 -5', '#fbeee8', 4.5, .95)
            I.line('M-14 4q10 -10 18 -2t14 -2', '#f4a8a8', 2, .9)


@icon('ham', 'Ham')
def ic_ham(I):  # ветчина: брус и ломти
    I.shadow(rx=50)
    I.p('M20 50Q24 30 52 30H70Q88 32 88 52V78L20 86Z', I.rg('#c8702a', .4, .3))
    for i, x in enumerate((50, 66, 82)):
        y = 70 + i * 8
        d = f'M{x - 26} {y}C{x - 28} {y - 24} {x - 12} {y - 30} {x + 4} {y - 28}C{x + 24} {y - 26} {x + 30} {y - 12} {x + 26} {y + 4}C{x + 20} {y + 20} {x - 20} {y + 22} {x - 26} {y}Z'
        I.p(d, '#fbe4dc')
        I.add(f'<g transform="translate({x} {y - 3}) scale(.86) translate({-x} {3 - y})">')
        I.p(d, I.rg('#ee8a90', .4, .18))
        I.add('</g>')
        I.line(f'M{x - 12} {y - 8}q10 -6 18 2M{x - 4} {y + 8}q8 -4 14 0', '#fbd8d4', 1.8, .9)


@icon('mortadella', 'Mortadella')
def ic_mortadella(I):
    I.shadow(rx=50)
    log(I, '#d8605e', -14, 27, 52, 56)
    slice_(I, 80, 72, 34, 38, '#d87878', '#f4b4ae')
    for i in range(9):
        a, t = i * 2.39996, math.sqrt((i + .5) / 9)
        I.c(80 + math.cos(a) * 26 * t, 72 + math.sin(a) * 28 * t, 3.8, '#fdf0e8')
    for x, y in ((72, 58), (94, 74), (70, 86), (88, 94), (66, 72)):
        I.e(x, y, 3, 2.2, '#7a9a2a', rot=x)


@icon('pastrami', 'Pastrami')
def ic_pastrami(I):
    I.shadow(rx=50)
    I.p('M14 58Q18 36 46 34H70Q86 36 86 54V76L16 86Z', I.rg('#4a2418', .35, .3))
    dots(I, 48, 52, 32, 14, 24, 1.7, '#14100c', .95)
    dots(I, 50, 54, 30, 14, 12, 1.5, '#c8a050', .95, seed=3)
    for x, y in ((56, 76), (74, 86), (90, 94)):
        with I.at(x, y, 1, -12):
            I.p('M-28 0C-26 -20 18 -24 26 -6C26 14 -20 16 -28 0Z', '#33170e')
            I.p('M-23 0C-21 -15 14 -19 21 -5C21 10 -16 11 -23 0Z', I.rg('#c04450', .4, .2))
            I.line('M-14 -3q12 -7 24 -1M-10 5q10 -3 18 0', '#f4c0b8', 1.8, .85)


@icon('roast_beef', 'Roast Beef')
def ic_roast_beef(I):
    plate(I, '#e8eef2')
    I.p('M18 62Q22 36 50 34H62Q80 38 78 60V82L22 82Z', I.rg('#7a3a1a', .4, .35))
    for x, y in ((68, 74), (82, 82), (94, 90)):
        I.e(x, y, 20, 24, '#6a3016', rot=-18)
        I.e(x, y, 17, 21, I.rg('#b86a58', .3, .2), rot=-18)
        I.e(x, y, 11, 14, I.rg('#d8505a', .35, .15), rot=-18)
    leaf(I, 28, 90, 1.1, -8, '#3f8a3a')


@icon('salo', 'Salo')
def ic_salo(I):
    I.shadow(rx=50)
    for i, x in enumerate((30, 55, 80)):
        y = 60 + i * 12
        I.p(f'M{x - 16} {y - 24}L{x + 12} {y - 32}L{x + 24} {y + 14}L{x - 4} {y + 24}Z', I.rg('#fdf4ee', .25, .12))
        I.p(f'M{x - 4} {y + 24}L{x + 24} {y + 14}V{y + 22}L{x - 4} {y + 32}Z', '#e8d8cc')
        I.p(f'M{x - 16} {y - 24}L{x + 12} {y - 32}L{x + 14} {y - 25}L{x - 14} {y - 17}Z', '#b8702a')
        I.line(f'M{x - 7} {y + 2}q12 -8 24 -6', '#e89090', 3.2, .9)
    dots(I, 62, 66, 34, 20, 10, 1.4, '#2a2018', .85)


@icon('pork_belly', 'Pork Belly')
def ic_pork_belly(I):
    I.shadow(rx=52)
    I.p('M14 50L40 34L114 48L90 66Z', I.rg('#d8a070', .4, .2))
    for i in range(7):
        I.line(f'M{28 + i * 11} {42 + i * 2}l-12 9', '#b87a4a', 2)
    front = 'M14 50L90 66V104L14 86Z'
    side = 'M90 66L114 48V84L90 104Z'
    I.p(front, '#fbeee4'); I.p(side, '#ead8cc')
    for k, w in ((12, 7), (24, 6)):
        I.line(f'M14 {50 + k}Q34 {50 + k + 1} 52 {58 + k}T90 {66 + k}', '#d8586a', w)
        I.line(f'M90 {66 + k}L114 {48 + k}', '#b84858', w)
    I.line('M14 51L90 67L114 49', '#e8b080', 3.5)


@icon('pork_ribs', 'Pork Ribs')
def ic_pork_ribs(I):
    I.shadow(rx=52)
    with I.at(64, 66, 1, -14):
        for i, x in enumerate((-36, -18, 0, 18, 36)):
            I.line(f'M{x} -22L{x + 3} -40', '#f6eeda', 8)
            I.c(x + 1, -40, 4.6, '#fbf6e8'); I.c(x + 6, -39, 4.2, '#fbf6e8')
        d = 'M-48 -22Q-36 -30 -27 -24Q-18 -30 -9 -24Q0 -30 9 -24Q18 -30 27 -24Q38 -30 48 -22L46 24Q0 36 -46 24Z'
        I.p(d, I.rg('#b83a1a', .45, .4))
        for x in (-27, -9, 9, 27):
            I.line(f'M{x} -22Q{x + 4} 4 {x} 27', '#6a1a0a', 3, .8)
        for x in (-38, -18, 0, 18, 37):
            I.line(f'M{x - 3} -14q8 6 2 22', '#f2905a', 2.4, .7)
        I.hl(-18, -10, 22, 4, -8, .6)


@icon('beef_jerky', 'Beef Jerky')
def ic_jerky(I):
    I.shadow(rx=50)
    for x, y, r in ((46, 52, -32), (76, 60, 22), (50, 82, 12), (84, 90, -24)):
        with I.at(x, y, 1, r):
            I.p('M-32 -6L-18 -11L-6 -7L10 -12L30 -7L33 4L18 10L2 7L-14 12L-30 6Z', I.rg('#6a2414', .4, .35))
            I.line('M-26 -2Q-6 -7 12 -3T28 0M-22 4Q-4 0 16 5', '#c06a40', 1.5, .85)


@icon('corned_beef', 'Corned Beef')
def ic_corned_beef(I):  # трапециевидная жестянка
    I.shadow(rx=48)
    I.p('M22 46H106L96 106Q95 110 90 110H38Q33 110 32 106Z', I.cyl('#a8161e', .4, .35))
    I.p('M25 62H103L99 90H29Z', '#f2d8a0')
    I.p('M20 40H108V48H20Z', I.cyl(METAL, .5, .4))
    I.e(64, 40, 44, 5, lt(METAL, .3))
    I.p('M46 70L74 66L86 74V84L58 88L46 80Z', '#b8404a')
    I.p('M46 70L58 78V88L46 80Z', '#8a2a34')
    I.p('M58 78L86 74V84L58 88Z', '#d8646a')
    I.line('M62 82l8 -2M74 80l7 -1', '#fbd8d0', 1.6)


@icon('spam', 'Spam')
def ic_spam(I):  # открытая банка ветчины и брусок
    I.shadow(rx=52)
    block(I, 14, 106, 50, 52, 16, '#1f3f8a')
    I.r(14, 66, 50, 20, 0, '#f2c41a')
    I.r(20, 71, 38, 10, 4, '#1f3f8a')
    block(I, 60, 108, 40, 30, 20, '#e88a88')
    dots(I, 80, 92, 18, 12, 14, 1.4, '#fbd0c8', .95)
    I.line('M66 74L84 63M78 77L96 66', '#c86868', 1.6, .8)
