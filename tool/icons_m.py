"""Иконки: овощи с «чужими» эмодзи, сухофрукты, сушёная зелень и пряности, тесто и пельмени."""
import math
from iconlib import *  # noqa: F401,F403
from icons_b import dots, leaf
from icons_h import heap
from icons_j import plate
from icons_g import sack


# ======================= овощи =======================
@icon('zucchini', 'Zucchini')
def ic_zucchini(I):
    I.shadow(rx=50)
    with I.at(66, 52, 1, -22):
        d = 'M-46 -9C-20 -12 10 -18 34 -16C52 -14 52 14 34 16C10 18 -20 12 -46 9Q-52 0 -46 -9Z'
        I.p(d, I.vg('#5a9a2a', '#1e4a10'))
        for y in (-8, 0, 8):
            I.line(f'M-40 {y * .8}Q0 {y} 42 {y}', '#a8d060', 1.4, .55)
        I.r(-58, -5, 12, 10, 3, I.cyl('#a8a84a', .4, .35))
        I.hl(6, -9, 24, 3, -3, .6)
    for x, y in ((48, 90), (78, 94)):
        I.e(x, y, 19, 15, '#2e6416')
        I.e(x, y - 1.5, 16.5, 12.5, I.rg('#eef4c0', .4, .15))
        dots(I, x, y - 1, 8, 5, 7, 1.3, '#d8c878')


def radish_one(I, x, y, r, c, tip='#f8f4ee', k=1.0, rot=0):
    with I.at(x, y, k, rot):
        I.line(f'M0 {r - 2}q-1 10 5 18', tip, 2)
        for a in (-125, -90, -55):
            leaf(I, 0, -r + 3, 1.15, a, '#3f9a2a')
        d = f'M0 {-r}C{r * 1.3} {-r} {r * 1.2} {r * .8} 0 {r + 3}C{-r * 1.2} {r * .8} {-r * 1.3} {-r} 0 {-r}Z'
        I.p(d, I.rg(c, .45, .35))
        with I.clip(d):
            I.e(0, r + 2, r * .7, r * .55, tip)
        I.hl(-r * .4, -r * .4, r * .28, r * .2)


@icon('black_radish', 'Black Radish')
def ic_black_radish(I):
    I.shadow(rx=46)
    radish_one(I, 52, 64, 31, '#2a2428', k=1.05, rot=-12)
    I.e(90, 90, 22, 18, '#2a2428')
    I.e(89, 88, 19, 15, I.rg('#fbfaf4', .3, .15))
    I.add('<ellipse cx="89" cy="88" rx="11" ry="8" fill="none" stroke="#dcd8c8" stroke-width="1.4"/>')


@icon('golden_beets', 'Golden Beets')
def ic_golden_beets(I):
    I.shadow(rx=44)
    for x, y, r, k, rot in ((82, 70, 22, 1, 20), (48, 78, 26, 1, -12)):
        with I.at(x, y, k, rot):
            for a, c in ((-120, '#3f8a2a'), (-80, '#4fa034'), (-50, '#3f8a2a')):
                I.line(f'M0 {-r + 3}q{(a + 90) / 5} -12 {(a + 90) / 2.4} -22', '#f2a81a', 2.6)
                leaf(I, (a + 90) / 2.4, -r - 18, .85, a, c)
            I.p(f'M0 {-r}C{r * 1.35} {-r} {r * 1.1} {r * .75} 0 {r}C{-r * 1.1} {r * .75} {-r * 1.35} {-r} 0 {-r}Z', I.rg('#f2a40e', .5, .35))
            I.line(f'M0 {r - 1}q1 8 7 12', '#c87a0a', 2.2)
            I.line(f'M{-r * .8} 0q{r * .8} 6 {r * 1.6} 0', '#c87a0a', 1.2, .6)
            I.hl(-r * .4, -r * .4, r * .3, r * .2)


@icon('butternut_squash', 'Butternut Squash')
def ic_butternut(I):
    I.shadow(rx=42)
    with I.at(64, 64, 1, 18):
        d = 'M-13 -44C-4 -50 8 -50 14 -42C18 -24 14 -12 22 0C36 12 38 42 18 50C6 56 -14 54 -26 44C-38 30 -30 8 -18 -2C-10 -14 -16 -30 -13 -44Z'
        I.p(d, I.rg('#eeb468', .45, .35))
        I.line('M-4 -40Q-6 -10 -14 14T-14 48M8 -38Q6 -12 12 8T14 46', '#c8843a', 1.4, .55)
        I.r(-5, -58, 10, 14, 3, I.cyl('#8a7a3a', .4, .35))
        I.hl(-14, 14, 6, 14, 20, .55)


@icon('parsnip', 'Parsnip')
def ic_parsnip(I):
    I.shadow(rx=46)
    for x, y, rot, k in ((72, 62, 52, .9), (60, 70, 36, 1.08)):
        with I.at(x, y, k, rot):
            for a in (-115, -90, -62):
                leaf(I, 0, -36, 1.2, a, '#5a9a34')
            d = 'M-15 -36Q0 -44 15 -36C18 -18 8 4 4 22L1 50Q0 53 -1 50L-4 22C-8 4 -18 -18 -15 -36Z'
            I.p(d, I.cyl('#f0e2b6', .5, .3))
            for yy, w in ((-28, 12), (-14, 9), (0, 6), (16, 3)):
                I.line(f'M{-w} {yy}q{w} 4 {w * 1.5} 1', '#c4ac74', 1.2, .85)


def okra_pod(I, x, y, rot, k=1.0):
    with I.at(x, y, k, rot):
        I.p('M-9 -28C0 -32 9 -30 9 -26C12 -6 8 18 0 36C-8 18 -12 -6 -9 -28Z', I.cyl('#6aa82a', .45, .35))
        I.line('M-3 -27Q-5 0 0 32M3 -27Q5 0 0 32', '#c0dc78', 1.3, .85)
        I.p('M-10 -27Q0 -22 10 -27L5 -36H-5Z', '#4a7a1e')
        I.line('M0 -35l2 -8', '#5a6a1e', 4)


@icon('okra', 'Okra')
def ic_okra(I):
    I.shadow(rx=46)
    okra_pod(I, 40, 64, -28)
    okra_pod(I, 70, 64, 6, 1.1)
    I.c(94, 90, 17, '#4a7a1e')
    for a in range(0, 360, 72):
        with I.at(94, 90, 1, a):
            I.e(0, -7, 6, 7, '#e4f0b8')
            I.c(0, -8, 2.6, '#fbfbe8')
    I.c(94, 90, 4, '#c8dc8a')


@icon('black_truffle', 'Black Truffle')
def ic_black_truffle(I):
    I.shadow(rx=46)
    d = 'M18 66C16 44 36 32 54 36C68 24 94 34 94 52C102 60 96 80 82 84C70 98 38 96 28 86C18 82 16 74 18 66Z'
    I.p(d, I.rg('#2e2428', .35, .45))
    with I.clip(d):
        for i in range(24):
            a, t = i * 2.39996, math.sqrt((i + .5) / 24)
            x, y = 56 + math.cos(a) * 36 * t, 62 + math.sin(a) * 30 * t
            I.p(f'M{f(x - 5)} {f(y + 2)}L{f(x)} {f(y - 5)}L{f(x + 5)} {f(y + 2)}Z', '#54444a', .85)
    I.e(86, 90, 28, 19, '#241a1e')
    I.e(85, 88, 25, 16, I.rg('#5a4640', .35, .25))
    for dd in ('M64 88q10 -10 18 0t20 -4', 'M72 98q8 -8 18 0', 'M74 78q10 6 22 2', 'M86 88q4 8 14 6'):
        I.line(dd, '#e8dcc8', 1.4, .9)
    I.hl(38, 48, 10, 5, -25, .4)


@icon('nori', 'Nori Sheets')
def ic_nori(I):
    I.shadow(rx=50)
    for dx, dy, c in ((14, -8, '#0e2a18'), (6, 0, '#16361e'), (-4, 8, '#1e4426')):
        I.p(f'M{22 + dx} {44 + dy}L{80 + dx} {26 + dy}L{104 + dx} {78 + dy}L{46 + dx} {100 + dy}Z', c)
        I.line(f'M{22 + dx} {44 + dy}L{80 + dx} {26 + dy}', '#5a8a52', 1.4, .8)
    with I.clip('M18 52L76 34L100 86L42 108Z'):
        for i in range(30):
            x, y = 24 + (i * 31) % 70, 42 + (i * 17) % 62
            I.line(f'M{x} {y}l7 -2', ('#4a7a3a', '#0a1e10')[i % 2], 1.6, .8)
    I.hl(46, 56, 18, 6, -18, .35)


# ======================= сухофрукты =======================
@icon('dried_apricots', 'Dried Apricots')
def ic_dried_apricots(I):
    I.shadow(rx=50)
    for x, y, r in ((42, 56, -20), (82, 52, 25), (62, 70, 5), (36, 86, 30), (90, 82, -30), (62, 94, -8)):
        with I.at(x, y, 1, r):
            I.p('M-21 0C-22 -12 -8 -16 2 -14C14 -17 23 -8 21 2C20 12 8 15 -2 13C-14 16 -21 9 -21 0Z', I.rg('#e8700e', .45, .35))
            I.line('M-12 -2q7 6 13 0t11 1M-8 6q8 4 16 -1', '#a8420a', 1.4, .75)
            I.hl(-7, -7, 7, 3, -12, .6)


@icon('dried_figs', 'Dried Figs')
def ic_dried_figs(I):
    I.shadow(rx=48)
    for x, y, r in ((84, 60, 28), (42, 66, -24)):
        with I.at(x, y, 1, r):
            d = 'M0 -24C4 -16 24 -12 25 2C26 18 12 22 0 22C-12 22 -26 18 -25 2C-24 -12 -4 -16 0 -24Z'
            I.p(d, I.rg('#c89858', .4, .35))
            I.line('M0 -20Q-14 -4 -14 16M0 -20Q2 0 0 18M0 -20Q14 -4 14 16', '#8a5e2a', 1.8, .75)
            I.line('M0 -24l3 -7', '#6a4a1e', 4)
            dots(I, -4, 0, 14, 12, 10, 1.2, '#f6e4bc', .9)
    I.e(66, 90, 24, 18, '#8a5e2a')
    I.e(66, 89, 20, 14, I.rg('#d8883a', .35, .3))
    dots(I, 66, 89, 15, 10, 18, 1.5, '#f8d878')


@icon('dried_pineapple', 'Dried Pineapple')
def ic_dried_pineapple(I):
    I.shadow(rx=50)
    for x, y in ((46, 54), (82, 66), (54, 86)):
        d = (f'M{x - 28} {y}C{x - 28} {y - 28} {x + 28} {y - 28} {x + 28} {y}C{x + 28} {y + 26} {x - 28} {y + 26} {x - 28} {y}Z'
             f'M{x - 8} {y}C{x - 8} {y + 8} {x + 8} {y + 8} {x + 8} {y}C{x + 8} {y - 8} {x - 8} {y - 8} {x - 8} {y}Z')
        I.p(d, I.rg('#f4b41a', .45, .3), extra=' fill-rule="evenodd"')
        for a in range(0, 360, 60):
            with I.at(x, y, 1, a):
                I.line('M0 -11Q2 -16 0 -20', '#c87e0a', 1.6, .75)
        dots(I, x, y, 24, 18, 5, 1.2, '#fff2b0', .95)


@icon('dried_mango', 'Dried Mango')
def ic_dried_mango(I):
    I.shadow(rx=50)
    for x, y, r in ((44, 58, -52), (62, 62, -34), (80, 68, -16), (58, 88, 8)):
        with I.at(x, y, 1, r):
            I.p('M-32 2C-24 -14 4 -16 32 -6Q36 0 30 5C8 0 -12 6 -26 14Q-36 10 -32 2Z', I.rg('#fb9c0e', .5, .3))
            I.line('M-24 4Q-2 -8 26 -2M-20 8Q-4 -1 14 0', '#d8700a', 1.1, .75)
            I.hl(-6, -7, 14, 2.4, -6, .6)


@icon('dried_apples', 'Dried Apples')
def ic_dried_apples(I):
    I.shadow(rx=50)
    for x, y in ((44, 54), (84, 62), (56, 86)):
        I.c(x, y, 27, '#b8321e')
        I.c(x, y, 23.5, I.rg('#f6e0b0', .4, .22))
        for a in range(0, 360, 72):
            with I.at(x, y, 1, a):
                I.p('M0 -2C-5 -6 -4 -13 0 -12C4 -13 5 -6 0 -2Z', '#b8803a')
                I.e(0, -8, 1.6, 2.8, '#4a2a0e')
        I.line(f'M{x - 17} {y - 6}q4 -9 13 -12M{x + 8} {y + 16}q8 -3 10 -10', '#d8b474', 1.4, .8)


def dried_berries(I, c, bowl, r=7, n=30):
    def d(I, x, y, i):
        with I.at(x, y, 1, (i * 53) % 180):
            I.p('M{0} 0C{0} {1} {2} {3} 0 {4}C{5} {0} {6} {2} {6} 0C{6} {7} {8} {9} 0 {10}C{3} {6} {0} {5} {0} 0Z'.format(
                *(f(r * k) for k in (-1, -.9, -.2, -.6, -.75, .5, 1, .8, .2, .6, .75))), I.rg(c, .45, .35))
            I.line(f'M{f(-r * .5)} 0q{f(r * .4)} {f(r * .4)} {f(r)} 0', lt(c, .35), 1.1, .8)
    heap(I, n, d, bowl=bowl, rx=36, ry=9, h=22, cy=82)


icon('dried_cranberries', 'Dried Cranberries')(lambda I: dried_berries(I, '#c0122a', '#f2ede4', 10, 14))
icon('dried_cherries', 'Dried Cherries')(lambda I: dried_berries(I, '#5a0a1e', '#d8a860', 12, 11))
icon('dried_blueberries', 'Dried Blueberries')(lambda I: dried_berries(I, '#2e2458', '#7ac0d8', 9, 15))


# ======================= сушёная зелень и пряности =======================
def spice(slug, product, powder, cap, art, label='#fbf6ea', flakes=None):
    @icon(slug, product)
    def d(I):
        shaker(I, powder, cap, None, fill=.82, label=None)
        if flakes:
            for i in range(14):
                x, y = 47 + (i * 17) % 34, 64 + (i * 23) % 44
                I.e(x, y, 3, 1.4, flakes[i % len(flakes)], rot=i * 41)
        I.e(64, 82, 18, 17, label)
        with I.at(64, 82, 1.15):
            art(I)


def s_oregano(I):
    I.line('M0 12Q-1 0 2 -11', '#5a7a2a', 1.4)
    for y in (-7, 0, 7):
        I.e(-5, y, 4.6, 3.2, I.rg('#5a8a3a', .45, .3), rot=25)
        I.e(5, y - 2, 4.6, 3.2, I.rg('#6a9a3a', .45, .3), rot=-25)
    I.c(2, -11, 3, '#b87ac8')


def s_dill(I):
    for a in (-50, -25, 0, 25, 50):
        with I.at(0, 11, 1, a):
            I.line('M0 0V-18M0 -9l-4 -5M0 -9l4 -5M0 -14l-3 -5M0 -14l3 -5', '#3f8a2a', 1.1)


def s_basil(I):
    I.p('M0 12C-12 6 -13 -6 0 -13C13 -6 12 6 0 12Z', I.rg('#3f9a2a', .45, .3))
    I.line('M0 10V-9M0 3l-6 -5M0 3l6 -5M0 -3l-4 -4M0 -3l4 -4', '#c8e8a0', 1, .9)


def s_parsley(I):
    from icons_e import flat_leaf
    I.line('M0 13V2', '#5a8a2a', 1.8)
    flat_leaf(I, -2, 4, .8, -45, '#3e8f2a'); flat_leaf(I, 2, 4, .8, 45, '#3e8f2a'); flat_leaf(I, 0, 2, .85, 0, '#4a9f30')


def s_mint(I):
    for x, y, a in ((0, 4, -90), (-1, 8, -165), (1, 8, -15)):
        with I.at(x, y, 1, a):
            I.p('M0 0L3 -5L6 -4L8 -7L11 -5L16 0L11 5L8 7L6 4L3 5Z', I.rg('#2fae72', .45, .3))
            I.line('M1 0H13', '#d0f4e0', .8)


def s_italian(I):
    I.r(-12, -11, 8, 22, 1.5, '#2f8a3a'); I.r(-4, -11, 8, 22, 0, '#ffffff'); I.r(4, -11, 8, 22, 1.5, '#d8302c')
    leaf(I, -8, 6, .85, -35, '#1e5a14')


def s_allspice(I):
    for x, y, r in ((-5, 3, 6.5), (6, 5, 5.5), (2, -6, 5.8)):
        I.c(x, y, r, I.rg('#7a4420', .5, .4))
        dots(I, x, y, r * .7, r * .7, 5, .7, '#3a1c0a')
        I.c(x - 1, y - r + 1.5, 1.4, '#c89a6a')


def s_sumac(I):
    for i in range(16):
        a, t = i * 2.39996, math.sqrt((i + .5) / 16)
        x, y = math.cos(a) * 8 * t, math.sin(a) * 11 * t - 1
        I.c(x, y, 3, I.rg('#a8142e', .5, .35))
    leaf(I, 3, -10, .6, -30)


def s_seed(c, kind):
    def d(I):
        for i, (x, y) in enumerate(((-7, -6), (2, -8), (8, -1), (-4, 1), (3, 5), (-8, 7), (9, 8), (-1, 11))):
            with I.at(x, y, 1, i * 47):
                if kind == 'caraway':
                    I.line('M-5 -1Q0 3 5 -1', c, 2.6)
                    I.line('M-3 0Q0 2 3 0', lt(c, .5), .6)
                elif kind == 'fennel':
                    I.e(0, 0, 5.2, 2.2, c)
                    I.line('M-4 -.7H4M-4 .8H4', dk(c, .35), .6)
                else:
                    I.p('M-3.5 1L-1 -3.5L3.5 -1L2 3Z', c)
    return d


def s_vanilla_flower(I):
    for a in (0, 72, 144, 216, 288):
        with I.at(0, 0, 1, a):
            I.e(0, -7, 4, 6.5, I.rg('#fbf4cc', .5, .2))
    I.c(0, 0, 3, '#f2b81a')


def s_ginger(I):
    I.p('M-12 4C-14 -4 -6 -6 -3 -3C-3 -10 5 -12 6 -5C12 -8 15 0 9 3C12 10 3 13 0 8C-5 12 -11 10 -12 4Z', I.rg('#e0b46a', .5, .35))
    I.line('M-6 -2q2 4 0 8M3 -7q1 4 -1 6M6 3q-2 3 -4 4', '#a8782e', .9)


def s_chili_flakes(I):
    for i, (x, y) in enumerate(((-6, -6), (4, -7), (8, 1), (-3, 0), (-8, 7), (3, 8))):
        with I.at(x, y, 1, i * 63):
            I.p('M-5 -2L2 -4L5 1L-1 4Z', I.rg('#e01c12', .45, .35))
    for x, y in ((0, -2), (-5, 3), (6, 7), (1, 3)):
        I.c(x, y, 1.6, '#fbe0a0')


def s_cayenne(I):
    I.p('M-10 -8C-3 -10 4 -6 7 0C9 5 9 9 12 12C4 12 -2 7 -5 2C-7 -2 -9 -4 -10 -8Z', I.rg('#d81408', .5, .35))
    I.line('M-9 -8q-2 -4 -5 -4', '#3c8d2f', 2.4)


def s_smoke(I):
    I.p('M-4 -1C4 -3 10 2 8 8C6 13 -3 13 -7 8C-9 4 -8 1 -4 -1Z', I.rg('#c8301a', .5, .35))
    I.line('M0 -2q-1 -3 2 -4', '#3c8d2f', 2)
    I.line('M-8 -3q-5 -4 0 -8M8 -3q5 -4 0 -9', '#8a8a92', 2.4)


spice('oregano', 'Oregano', '#7a8a4a', '#2f6a3a', s_oregano, flakes=('#a8b870', '#4a5a24'))
spice('dried_dill', 'Dried Dill', '#5a8a3a', '#e8c81a', s_dill, flakes=('#8aba5a', '#2e5a1e'))
spice('dried_basil', 'Dried Basil', '#4a6a2a', '#b8281a', s_basil, flakes=('#7a9a4a', '#243a12'))
spice('dried_parsley', 'Dried Parsley', '#4a9a3a', '#2f6fa8', s_parsley, flakes=('#8ac862', '#2a6a1e'))
spice('dried_mint', 'Dried Mint', '#6a9a6a', '#1fa88a', s_mint, flakes=('#a8d0a8', '#3a6a4a'))
spice('italian_herbs', 'Italian Herbs', '#8a8a42', '#3a3a40', s_italian, flakes=('#c8381a', '#4a7a24', '#d8c870'))
spice('allspice', 'Allspice', '#6a3a1a', '#d8a640', s_allspice)
spice('sumac', 'Sumac', '#8a0e28', '#e8e0d0', s_sumac)
spice('caraway_seeds', 'Caraway Seeds', '#7a5a34', '#8a3a2a', s_seed('#5a3414', 'caraway'), flakes=('#3a220e', '#b8905a'))
spice('fennel_seeds', 'Fennel Seeds', '#a8b062', '#4a8a2a', s_seed('#8a9a34', 'fennel'), flakes=('#d8dc9a', '#6a7a2a'))
spice('nigella_seeds', 'Nigella Seeds', '#1c1a20', '#c8c8d0', s_seed('#14121a', 'nigella'))
spice('vanilla', 'Vanilla', '#3a2010', '#e8cc7a', s_vanilla_flower, '#5a3418')
spice('ginger_powder', 'Ginger Powder', '#e0b45a', '#a8581a', s_ginger)
spice('chili_flakes', 'Chili Flakes', '#b81c0e', '#2a2a30', s_chili_flakes, flakes=('#fbe0a0', '#f2502a', '#6a0a04'))
spice('cayenne', 'Cayenne Pepper', '#e0300a', '#f2c41a', s_cayenne)
spice('smoked_paprika', 'Smoked Paprika', '#8a1e0e', '#4a4a52', s_smoke)


# ======================= тесто, пельмени =======================
@icon('puff_pastry', 'Puff Pastry')
def ic_puff(I):
    I.shadow(rx=50)
    for i, y in enumerate((96, 88, 80, 72, 64)):
        I.p(f'M14 {y - 10}L70 {y + 10}L114 {y - 12}V{y - 6}L70 {y + 17}L14 {y - 3}Z', ('#f2d890', '#fbeab8')[i % 2])
        I.line(f'M14 {y - 3}L70 {y + 17}L114 {y - 6}', '#c8a458', 1.2)
    I.p('M14 54L58 32L114 52L70 74Z', I.rg('#fbecbc', .35, .15))
    I.p('M84 41Q108 30 118 44Q110 46 106 56L96 52Z', '#f2d88e')
    I.line('M88 42q16 -6 24 3', '#fdf4d4', 2)
    I.hl(48, 48, 16, 4, -18, .6)


@icon('phyllo', 'Phyllo Dough')
def ic_phyllo(I):  # тонкие полупрозрачные листы и рулон
    I.shadow(rx=50)
    for dy, op in ((18, .95), (10, .85), (2, .8)):
        I.p(f'M10 {72 + dy}Q36 {54 + dy} 60 {50 + dy}Q90 {58 + dy} 118 {66 + dy}Q90 {76 + dy} 68 {90 + dy}Q38 {78 + dy} 10 {72 + dy}Z', '#fbf0cc', op)
        I.line(f'M10 {72 + dy}Q38 {78 + dy} 68 {90 + dy}Q90 {76 + dy} 118 {66 + dy}', '#c8aa6a', 1.2, .9)
    with I.at(62, 42, 1, -20):
        I.r(-40, -14, 74, 28, 5, I.vg('#fdf2d2', '#d8bc7e'))
        I.e(34, 0, 9, 14, '#f2dcaa')
        I.line('M34 -9c6 0 6 18 0 17c-5 -2 -4 -13 0 -12c3 2 2 7 0 6', '#a8844a', 1.4)
        I.hl(-10, -7, 22, 2.5, 0, .7)


def pinched(I, x, y, k=1.0, rot=0, c='#f4e6c4'):
    """Пельмень: «ушко» — полумесяц, концы склеены."""
    with I.at(x, y, k, rot):
        I.p('M-20 4C-24 -14 -8 -22 4 -20C20 -18 26 -2 20 8C16 14 10 8 8 4C4 14 -16 18 -20 4Z', I.rg(c, .5, .22))
        I.p('M-6 -2C-2 -12 12 -10 13 -1C10 5 4 4 3 0C0 5 -5 4 -6 -2Z', I.rg(lt(c, .2), .4, .2))
        I.line('M-17 -2q3 -12 15 -14t19 6', dk(c, .18), 1.4, .8)
        I.hl(-9, -10, 7, 3, -25, .7)


@icon('pelmeni', 'Pelmeni')
def ic_pelmeni(I):
    plate(I, '#2f6fa8')
    for x, y, k, r in ((48, 60, 1, -20), (82, 62, 1, 25), (36, 82, 1, 10), (66, 80, 1.1, -5), (92, 84, .95, 40)):
        pinched(I, x, y, k, r)
    leaf(I, 62, 50, .8, -50, '#3f8a2a')


def crescent(I, x, y, k=1.0, rot=0, c='#f6ead0'):
    with I.at(x, y, k, rot):
        d = 'M-28 8C-26 -16 26 -16 28 8Q0 18 -28 8Z'
        I.p(d, I.rg(c, .5, .22))
        I.line('M-27 5C-23 -16 23 -16 27 5', dk(c, .14), 5, .9)
        for i in range(-3, 4):
            x2 = i * 6.4
            y2 = -11 + (i * i) * 1.1
            I.line(f'M{f(x2 - 2)} {f(y2 - 3)}l3 6', dk(c, .28), 1.2, .8)
        I.hl(-10, -2, 10, 3.5, -12, .65)


@icon('vareniki', 'Vareniki')
def ic_vareniki(I):
    plate(I, '#b8302a')
    crescent(I, 50, 62, 1, -18); crescent(I, 82, 72, .95, 24); crescent(I, 52, 86, 1.05, 4)
    I.p('M80 94C80 86 100 86 100 93C102 99 82 100 80 94Z', I.rg('#fffdf6', .2, .12))
    dots(I, 62, 66, 26, 14, 9, 1.4, '#3f8a2a')


@icon('cherry_vareniki', 'Cherry Vareniki')
def ic_cherry_vareniki(I):
    plate(I, '#f2ede4')
    crescent(I, 48, 62, 1, -18, '#f6d8d0'); crescent(I, 82, 76, 1, 20, '#f4d0cc'); crescent(I, 52, 88, .95, 2, '#f6d8d0')
    for x, y in ((84, 54), (96, 62)):
        I.line(f'M{x} {y - 6}Q{x - 2} {y - 20} {x - 10} {y - 22}', '#4a7a24', 1.8)
        I.c(x, y, 8, I.rg('#c8102a', .55, .35))
    I.line('M36 70q10 10 22 2t24 12', '#8a0420', 3.5, .8)


@icon('khinkali', 'Khinkali')
def ic_khinkali(I):
    plate(I, '#3a4a5a')
    for x, y, k in ((82, 62, .92), (44, 70, 1.05), (72, 84, 1.1)):
        with I.at(x, y, k):
            d = 'M-5 -26H5C6 -18 8 -14 14 -10C28 -2 28 16 14 20Q0 25 -14 20C-28 16 -28 -2 -14 -10C-8 -14 -6 -18 -5 -26Z'
            I.p(d, I.rg('#f2e2ba', .5, .28))
            for xx in (-19, -11, -3, 6, 14, 20):
                I.line(f'M{f(xx * .16)} -16Q{f(xx * .7)} -6 {xx} 7', '#cdb280', 1.2, .9)
            I.e(0, -27, 7, 4.5, I.rg('#e8d4a4', .4, .25))
            I.hl(-10, 0, 6, 8, 30, .55)


@icon('manti', 'Manti')
def ic_manti(I):
    plate(I, '#e8eef2')
    for x, y, k in ((82, 62, .9), (44, 68, .98), (66, 84, 1.08)):
        with I.at(x, y, k):
            I.p('M-26 4C-28 -12 -16 -20 0 -20C16 -20 28 -12 26 4C24 18 -24 18 -26 4Z', I.rg('#f4e8c8', .5, .25))
            I.line('M-19 -10Q-4 -6 0 4Q4 -6 19 -10M-16 12Q-4 8 0 4Q4 8 16 12', '#c8ac74', 2)
            I.e(0, 3, 5, 3.5, '#b87a5a')
            I.hl(-10, -10, 8, 4, -20, .65)
    I.c(68, 58, 2, '#c82a1a'); I.c(56, 96, 2, '#3f8a2a')


@icon('gyoza', 'Gyoza')
def ic_gyoza(I):
    plate(I, '#22262e')
    for x, y, r in ((52, 62, -16), (68, 76, -16), (84, 90, -16)):
        with I.at(x, y, 1, r):
            I.p('M-32 8C-30 -18 20 -22 32 4Q16 14 -32 8Z', I.rg('#f2dcae', .5, .25))
            I.p('M-32 8Q0 4 32 4Q18 15 -4 15Q-24 15 -32 8Z', I.vg('#e8961e', '#9a4e08'))
            for i in range(6):
                xx = -20 + i * 8
                I.line(f'M{xx} {-9 + abs(i - 2.5) * 1.6}q5 2 4 8', '#c8a466', 1.4, .9)
            I.hl(-10, -7, 12, 3, -8, .6)
    dots(I, 40, 94, 10, 5, 5, 1.6, '#4a9a2a')


# ======================= мука и крахмал =======================
def flour(slug, product, color, band, art):
    @icon(slug, product)
    def d(I):
        sack(I, color, art, band=band)


def f_rye(I):
    I.line('M0 12V-4', '#8a6a2a', 1.4)
    for y in (-10, -5, 0, 5):
        I.line(f'M0 {y + 3}L-6 {y - 3}M0 {y + 3}L6 {y - 3}', '#a87a2a', 2.6)
        I.line(f'M-6 {y - 3}l-3 -6M6 {y - 3}l3 -6', '#a87a2a', .8)


def f_rice(I):
    for x, y, r in ((-6, -5, -30), (3, -8, 20), (7, 3, -50), (-3, 2, 70), (-6, 10, 15), (4, 10, -15)):
        I.e(x, y, 2.8, 5.4, I.rg('#fffdf4', .4, .18), rot=r)


def f_almond(I):
    from icons_l import almond
    almond(I, -4, 0, -20, .52); almond(I, 6, 2, 28, .46)


def f_chickpea(I):
    from icons_l import a_chickpeas
    a_chickpeas(I)


def f_buckwheat(I):
    for x, y, r in ((-6, -4, 0), (5, -6, 40), (0, 4, 190), (-7, 8, 100), (8, 7, 300)):
        with I.at(x, y, 1.15, r):
            I.p('M0 -5L4.5 3.5H-4.5Z', I.rg('#7a4420', .5, .35))


flour('rye_flour', 'Rye Flour', '#c8a882', '#4a3420', f_rye)
flour('rice_flour', 'Rice Flour', '#8ac8d8', '#d8302c', f_rice)
flour('almond_flour', 'Almond Flour', '#f6e4cc', '#a8581a', f_almond)
flour('chickpea_flour', 'Chickpea Flour', '#f2cc5a', '#2f6a4a', f_chickpea)
flour('buckwheat_flour', 'Buckwheat Flour', '#a8b890', '#5a3a1e', f_buckwheat)


def starch(slug, product, front, art):
    icon(slug, product)(lambda I: box(I, front, art, band='#f4f0e4'))


def e_corn(I):
    from icons_l import a_corn
    I.c(0, 0, 15, '#fbf7ee'); a_corn(I)


def e_potato(I):
    I.c(0, 0, 15, '#fbf7ee')
    I.e(0, 1, 12, 9, I.rg('#c8984e', .5, .35), rot=-25)
    for x, y in ((-5, 3), (2, -3), (5, 3), (-1, 6)):
        I.c(x, y, 1, '#7a5426')


starch('corn_starch', 'Corn Starch', '#1f6ab8', e_corn)
starch('potato_starch', 'Potato Starch', '#b8502a', e_potato)
