"""Иконки: орехи и семечки, ореховые пасты, консервы в жестяных банках, соленья, соусы и джемы в стекле."""
import math
from iconlib import *  # noqa: F401,F403
from icons_b import dots, leaf
from icons_a import em_pickle, em_hazelnut
from icons_g import em_apple
from icons_h import heap


# ======================= орехи =======================
def almond(I, x, y, r=0, k=1.0):
    with I.at(x, y, k, r):
        I.p('M0 -22C10 -14 16 -2 15 8C14 18 7 22 0 22C-7 22 -14 18 -15 8C-16 -2 -10 -14 0 -22Z', I.rg('#b86a2e', .45, .35))
        for d in ('M-6 -10Q-10 4 -6 18', 'M0 -16Q-1 2 0 18', 'M6 -10Q10 4 6 18'):
            I.line(d, '#7a3e14', 1, .6)
        I.hl(-6, -6, 4, 7, 25, .55)


@icon('almonds', 'Almonds')
def ic_almonds(I):
    I.shadow(rx=46)
    almond(I, 84, 62, 35, 1.15)
    almond(I, 44, 66, -30, 1.15)
    almond(I, 66, 86, 78, 1.15)


def walnut(I, x, y, k=1.0, r=0):
    with I.at(x, y, k, r):
        d = 'M0 -24C8 -28 18 -22 20 -14C28 -8 26 4 20 10C20 20 8 26 0 22C-8 26 -20 20 -20 10C-26 4 -28 -8 -20 -14C-18 -22 -8 -28 0 -24Z'
        I.p(d, I.rg('#c8904a', .45, .35))
        I.line('M0 -23Q-3 -10 1 0T0 22', '#7a4a1e', 2.4)
        for s in (-1, 1):
            I.line(f'M{s * 6} -17q{s * 8} 1 {s * 5} 8t{s * 8} 8M{s * 5} -3q{s * 7} 2 {s * 3} 9t{s * 6} 8', '#8a5626', 1.8, .85)
        I.hl(-9, -13, 6, 5, -30, .5)


@icon('walnuts', 'Walnuts')
def ic_walnuts(I):
    I.shadow(rx=48)
    walnut(I, 78, 56, 1.2, 15)
    walnut(I, 46, 82, 1.1, -22)


@icon('cashews', 'Cashews')
def ic_cashews(I):
    I.shadow(rx=46)
    for x, y, r in ((50, 48, -15), (82, 62, 60), (42, 78, -75), (68, 90, 20)):
        with I.at(x, y, 1.05, r):
            I.p('M-24 6C-26 -14 -8 -22 8 -18C22 -14 28 0 22 10C18 16 10 14 10 8C12 0 4 -4 -4 -2C-12 0 -8 14 -16 15C-22 16 -23 12 -24 6Z', I.rg('#f2d49a', .5, .3))
            I.line('M-18 4C-16 -8 -4 -12 8 -9', '#c89a58', 1.2, .7)
            I.hl(-8, -11, 9, 3, -12, .65)


@icon('hazelnuts', 'Hazelnuts')
def ic_hazelnuts(I):
    I.shadow(rx=46)
    for x, y, k, r in ((84, 60, 2.1, 20), (44, 64, 2.2, -18), (66, 88, 2.0, 4)):
        with I.at(x, y, k, r):
            em_hazelnut(I)


@icon('pecans', 'Pecans')
def ic_pecans(I):
    I.shadow(rx=46)
    for x, y, r in ((46, 58, -38), (82, 62, 28), (62, 90, 80)):
        with I.at(x, y, 1, r):
            I.p('M0 -30C12 -26 17 -10 17 2C17 18 9 30 0 30C-9 30 -17 18 -17 2C-17 -10 -12 -26 0 -30Z', I.rg('#a8481a', .4, .35))
            I.line('M0 -27V27', '#4a1a06', 3)
            for s in (-1, 1):
                I.line(f'M{s * 7} -20q{s * 5} 8 0 14t{s * 1} 14t{-s * 1} 12M{s * 12} -8q{s * 2} 8 {-s} 16', '#6a2a0a', 1.6, .85)
            I.hl(-8, -12, 3.5, 9, 15, .5)


@icon('pine_nuts', 'Pine Nuts')
def ic_pine_nuts(I):
    def d(I, x, y, i):
        with I.at(x, y, 1, (i * 67) % 180 - 90):
            I.p('M-10 0C-5 -6 5 -6 10 -1Q12 2 8 4C2 7 -6 5 -10 0Z', I.rg('#f4e2b0', .55, .28))
            I.c(-8, 0, 1.4, '#a87a3a')
    heap(I, 28, d, h=28)


@icon('macadamia', 'Macadamia')
def ic_macadamia(I):
    I.shadow(rx=48)
    I.c(80, 56, 29, I.rg('#7a4418', .5, .4))
    I.line('M60 38Q80 52 104 48', '#3a1e08', 2, .7)
    I.hl(68, 42, 10, 7)
    for x, y, r in ((40, 70, 20), (66, 90, 19), (96, 90, 14)):
        I.c(x, y, r, I.rg('#f6e0b0', .55, .25))
        I.line(f'M{x - r * .7} {y + 1}Q{x} {y + 6} {x + r * .7} {y - 3}', '#d0ac70', 1.4, .75)
        I.hl(x - r * .35, y - r * .4, r * .3, r * .22)


@icon('pistachios', 'Pistachios')
def ic_pistachios(I):
    I.shadow(rx=48)
    for x, y, r in ((46, 54, -30), (84, 62, 35), (56, 88, 10)):
        with I.at(x, y, 1.05, r):
            I.p('M0 -26C16 -22 20 -6 18 6C16 20 8 26 0 26C-8 26 -16 20 -18 6C-20 -6 -16 -22 0 -26Z', I.rg('#ecd4a4', .5, .3))
            I.p('M0 -25C9 -14 10 10 0 24C-10 10 -9 -14 0 -25Z', '#6a4a1e')
            I.p('M0 -19C6 -10 7 8 0 20C-7 8 -6 -10 0 -19Z', I.rg('#9ac83a', .45, .35))
            I.p('M-5 -8C-2 -16 4 -14 5 -4C1 -8 -2 -8 -5 -8Z', '#8a3a6a', .75)
            I.hl(-12, -8, 3.5, 9, 15, .6)


@icon('brazil_nuts', 'Brazil Nuts')
def ic_brazil(I):
    I.shadow(rx=48)
    for x, y, r in ((50, 56, -35), (82, 66, 40), (54, 90, 82)):
        with I.at(x, y, 1, r):
            I.p('M-2 -34C14 -24 18 6 12 24C6 34 -10 32 -14 22C-18 4 -14 -24 -2 -34Z', I.rg('#6a3a1e', .45, .4))
            I.p('M-2 -34C4 -16 6 8 2 30C12 24 18 6 12 -14Q8 -26 -2 -34Z', '#3e1e0a', .75)
            dots(I, -4, 0, 7, 22, 10, 1, '#b8885a', .7)
            I.hl(-8, -10, 3, 12, 6, .5)


@icon('chestnuts', 'Chestnuts')
def ic_chestnuts(I):
    I.shadow(rx=48)
    for x, y, k, r in ((82, 60, 1.05, 18), (44, 66, 1.0, -20), (66, 86, 1.1, 0)):
        with I.at(x, y, k, r):
            d = 'M0 -28Q4 -20 12 -16C26 -8 28 8 20 18C10 26 -10 26 -20 18C-28 8 -26 -8 -12 -16Q-4 -20 0 -28Z'
            I.p(d, I.rg('#8a3416', .45, .4))
            with I.clip(d):
                I.e(0, 24, 28, 12, '#d8b484')
            I.line('M0 -28l1 -4', '#c8a06a', 2.4)
            I.hl(-10, -8, 8, 5, -35, .75)


# ======================= семечки (в мисочках) =======================
def seed_bowl(I, seed, bowl, bg, rx=3.4, ry=2, n=46, alt=None, rim=None):
    I.shadow(rx=48, cy=108)
    I.p('M16 70H112Q108 104 82 110H46Q20 104 16 70Z', I.cyl(bowl, .45, .35))
    I.e(64, 70, 48, 16, rim or dk(bowl, .25))
    I.p('M22 70C30 52 48 46 64 46C80 46 98 52 106 70C92 82 36 82 22 70Z', I.rg(bg, .3, .25))
    for i in range(n):
        a, t = i * 2.39996, math.sqrt((i + .5) / n)
        x, y = 64 + math.cos(a) * 37 * t, 68 + math.sin(a) * 10 * t - (1 - t * t) * 15
        c = alt[i % len(alt)] if alt else seed
        I.e(x, y, rx, ry, c, rot=(i * 53) % 180)


icon('sesame_seeds', 'Sesame Seeds')(lambda I: seed_bowl(I, '#fbeecb', '#2a3a4a', '#d8bc80', 4.4, 2.4, 44))
icon('black_sesame_seeds', 'Black Sesame Seeds')(lambda I: seed_bowl(I, '#15121a', '#e8e2d4', '#2e2a34', 4.4, 2.4, 40, ('#15121a', '#4a4452', '#15121a')))
icon('chia_seeds', 'Chia Seeds')(lambda I: seed_bowl(I, None, '#7a3a8a', '#6a6064', 3.2, 2.7, 44, ('#2e2a2e', '#b8b0ac', '#6a5a52', '#ece6de')))
icon('flax_seeds', 'Flax Seeds')(lambda I: seed_bowl(I, None, '#3a7a52', '#8a4a1a', 5, 2.6, 38, ('#b86a1e', '#8a4a14', '#d89040')))
icon('poppy_seeds', 'Poppy Seeds')(lambda I: seed_bowl(I, None, '#c8302c', '#30344a', 2.2, 2, 50, ('#12141e', '#5a6484', '#2a2e44')))
icon('hemp_seeds', 'Hemp Seeds')(lambda I: seed_bowl(I, None, '#b8742a', '#c8c49a', 3.6, 3.2, 42, ('#f4f0d4', '#9aaa6a', '#e0d8ac')))


@icon('sunflower_seed_butter', 'Sunflower Seed Butter')
def ic_sunbutter(I):
    from icons_h import em_sunflower
    jar(I, '#b8862a', '#f8c81a', '#fbf3d8', em_sunflower)


# ======================= ореховые пасты =======================
def em_peanut(I):
    I.p('M-3 -12C4 -13 9 -7 6 -2C5 0 6 2 8 4C11 10 5 14 -1 12C-8 11 -9 5 -6 1C-5 -1 -6 -3 -7 -5C-9 -9 -7 -12 -3 -12Z', I.rg('#e2b46a', .5, .3))
    I.line('M-3 -8l5 3M-4 6l7 2M-2 0l4 1', '#a8742e', 1, .8)


def spread(I, c, lid, label, em):
    jar(I, c, lid, label, em)
    I.p('M40 50q10 -5 20 0t20 0v6q-10 5 -20 0t-20 0Z', lt(c, .3), .75)


icon('peanut_butter', 'Peanut Butter')(lambda I: spread(I, '#c8842a', '#d8302c', '#f8dc8a', em_peanut))
icon('almond_butter', 'Almond Butter')(lambda I: spread(I, '#a86a34', '#6a3a1e', '#f4ecdc', lambda I: almond(I, 0, 0, 25, .55)))
icon('cashew_butter', 'Cashew Butter')(lambda I: spread(I, '#dcb470', '#2f8a6a', '#eaf4ec', lambda I: I.p(
    'M-12 4C-13 -8 -3 -12 5 -10C12 -7 14 2 11 6C8 9 4 8 4 4C5 0 1 -3 -3 -1C-7 1 -5 8 -9 9Q-12 9 -12 4Z', I.rg('#e8c070', .5, .35))))


@icon('tahini', 'Tahini')
def ic_tahini(I):
    I.shadow(rx=50, cy=108)
    I.p('M16 68H112Q108 104 82 110H46Q20 104 16 68Z', I.cyl('#b85a34', .35, .35))
    I.e(64, 68, 48, 16, '#8a3a20')
    I.e(64, 69, 42, 13, I.rg('#e8cc94', .45, .2))
    I.line('M40 70q4 -10 24 -9t18 8q-6 6 -18 4t-8 -7', '#f6e6bc', 3.6)
    I.p('M72 22L100 12Q106 12 105 18L80 32Z', I.cyl(METAL, .5, .35))
    I.e(74, 29, 11, 6, I.rg('#e8cc94', .45, .25), rot=-22)
    I.line('M68 33Q60 44 62 64', '#e8cc94', 4.5)
    dots(I, 88, 76, 9, 3, 6, 1.2, '#fbf0cc')


# ======================= консервы в жестяных банках =======================
def label_art(art, bg='#fbf7ee'):
    def d(I):
        I.e(0, 0, 17, 15, bg)
        art(I)
    return d


def tin(slug, product, label, art, band=None):
    icon(slug, product)(lambda I: can(I, label, label_art(art), band=band, h=(28, 106), rx=32))


def a_corn(I):
    I.p('M-6 10C-10 -2 -5 -13 0 -13C5 -13 10 -2 6 10Z', I.rg('#fbd21a', .5, .3))
    for y in range(-8, 10, 4):
        for x in (-3.5, 0, 3.5):
            I.c(x, y, 1.5, '#ffe866')
    I.p('M-3 12C-14 10 -12 -2 -8 -6C-8 2 -5 7 2 10Z', '#4f9a33')
    I.p('M3 12C14 10 12 -2 8 -6C8 2 5 7 -2 10Z', '#6ab03a')


def a_peas(I):
    I.p('M-14 2C-8 14 10 12 14 -4C6 0 -6 4 -14 2Z', '#3f8a2a')
    for x, y in ((-7, 3), (0, 1), (7, -3)):
        I.c(x, y, 4.6, I.rg('#8ac83a', .55, .3))


def a_gbeans(I):
    for dx in (-6, 0, 6):
        I.line(f'M{dx - 5} 10Q{dx - 3} -4 {dx + 7} -11', '#3f8a24', 3.4)
        I.line(f'M{dx - 4} 7Q{dx - 2} -4 {dx + 5} -9', '#8ac852', 1)


def a_tomato(I):
    I.c(0, 2, 11, I.rg('#e63a2b', .5, .3))
    I.p('M0 -9L3 -4L9 -7L5 -2L-5 -2L-9 -7L-3 -4Z', '#3f8f2a')


def a_peach(I):
    I.c(-3, 1, 9, I.rg('#fb9a3a', .5, .3)); I.c(4, 2, 8.5, I.rg('#f26a3a', .5, .3))
    leaf(I, 1, -7, .6, -35)


def a_pineapple(I):
    I.e(0, 4, 8, 10, I.rg('#f2b01a', .5, .35))
    I.line('M-6 -2L6 10M-7 4L2 13M-2 -5L8 5M6 -2L-6 10M7 4L-2 13M2 -5L-8 5', '#a8660a', .9, .8)
    I.p('M0 -4L-8 -12L-3 -9L-2 -15L1 -9L5 -14L4 -8L9 -11Z', '#3f8a2a')


def a_pear(I):
    I.p('M0 -10C5 -10 5 -4 6 -1C12 3 11 13 0 13C-11 13 -12 3 -6 -1C-5 -4 -5 -10 0 -10Z', I.rg('#c8d83a', .55, .3))
    I.line('M0 -9Q0 -13 3 -14', '#6a4a1e', 1.6)


def a_apricot(I):
    I.c(-4, 2, 8, I.rg('#fbaa1e', .5, .3))
    I.e(6, 4, 7.5, 8, I.rg('#fbc45a', .4, .2)); I.e(6, 4, 3, 4, '#8a4a1e')
    leaf(I, -3, -6, .6, -40)


def a_mandarin(I):
    I.c(0, 1, 11, I.rg('#fb8a0a', .5, .3))
    I.c(0, 1, 8.5, '#ffd89a')
    for a in range(0, 360, 45):
        with I.at(0, 1, 1, a):
            I.p('M0 0L-3 -7Q0 -9 3 -7Z', '#fb9a14')


def a_cherry(I):
    I.line('M-6 4Q-2 -8 4 -12M6 6Q6 -4 4 -12', '#4a7a24', 1.6)
    I.c(-6, 5, 6.2, I.rg('#c81024', .55, .35)); I.c(6, 7, 6.2, I.rg('#c81024', .55, .35))


def a_chickpeas(I):
    for x, y in ((-6, 3), (5, 5), (0, -5)):
        I.c(x, y, 5.6, I.rg('#e8c27a', .55, .35))
        I.line(f'M{x} {y - 5}q-2 4 1 6', '#b08a42', 1)


def a_lentils(I):
    for i, (x, y) in enumerate(((-7, -4), (1, -7), (7, -1), (-5, 4), (3, 3), (-1, 10), (8, 7))):
        I.e(x, y, 4.6, 3.4, I.rg('#9a642a', .55, .3), rot=i * 37)


def a_carrot(I):
    I.p('M-12 11C-8 4 0 -6 5 -8Q10 -8 8 -3C4 3 -5 10 -12 11Z', I.rg('#f8761a', .5, .3))
    leaf(I, 6, -6, .55, -80); leaf(I, 6, -6, .55, -30)


def a_pumpkin(I):
    for x, rx in ((-6, 7), (6, 7), (0, 6)):
        I.e(x, 3, rx, 9.5, I.rg('#f27a0a', .5, .35))
    I.line('M0 -6Q0 -11 4 -12', '#4a7a24', 2.4)


def a_beans(c):
    def d(I):
        for x, y, r in ((-6, -3, -30), (5, -5, 20), (0, 5, 75), (-7, 8, 10), (8, 6, -50)):
            I.e(x, y, 5.6, 3.6, I.rg(c, .5, .3), rot=r)
    return d


def a_beet(I):
    I.c(0, 3, 9.5, I.rg('#8a1a4a', .5, .35))
    I.line('M0 11Q1 14 4 15', '#8a1a4a', 1.4)
    leaf(I, 0, -5, .65, -100); leaf(I, 0, -5, .65, -50)


tin('canned_corn', 'Canned Corn', '#2f8a3a', a_corn, '#f8d21a')
tin('canned_peas', 'Canned Peas', '#c8e0f0', a_peas, '#3f8a2a')
tin('canned_green_beans', 'Canned Green Beans', '#1f6a42', a_gbeans, '#e8e0c0')
tin('canned_tomatoes', 'Canned Tomatoes', '#d8281e', a_tomato, '#2f7a34')
tin('canned_peaches', 'Canned Peaches', '#f8a02a', a_peach, '#c83a1a')
tin('canned_pineapple', 'Canned Pineapple', '#1f7ac0', a_pineapple, '#f8c81a')
tin('canned_pears', 'Canned Pears', '#7aa82a', a_pear, '#f4ecc8')
tin('canned_apricots', 'Canned Apricots', '#7a3a8a', a_apricot, '#fbaa1e')
tin('canned_mandarins', 'Canned Mandarins', '#1f5aa8', a_mandarin, '#fb8a0a')
tin('canned_cherries', 'Canned Cherries', '#8a0e2a', a_cherry, '#f2c8d0')
tin('canned_chickpeas', 'Canned Chickpeas', '#e8862a', a_chickpeas, '#2a6a5a')
tin('canned_lentils', 'Canned Lentils', '#6a8a3a', a_lentils, '#8a4a1e')
tin('canned_carrot', 'Canned Carrot', '#f2e4c0', a_carrot, '#f27a1a')
tin('canned_pumpkin', 'Canned Pumpkin', '#5a3a22', a_pumpkin, '#f2a01a')
tin('canned_beans', 'Canned Beans', '#a8521a', a_beans('#c87a3a'), '#f4e0b8')
tin('canned_black_beans', 'Canned Black Beans', '#2a2a34', a_beans('#24202c'), '#e8b82a')
tin('canned_beets', 'Canned Beets', '#e8dce8', a_beet, '#8a1a4a')


@icon('baked_beans', 'Baked Beans')
def ic_baked_beans(I):  # открытая банка с фасолью в томате
    I.shadow(rx=44)
    I.p('M28 48V104A36 9 0 0 0 100 104V48Z', I.cyl(METAL, .5, .4))
    I.p('M28 60V96A36 9 0 0 0 100 96V60A36 9 0 0 1 28 60Z', I.cyl('#1f8aa0', .4, .35))
    I.e(64, 48, 36, 10, '#e0e4e8')
    I.e(64, 49, 32, 8, '#b83a0e')
    for i in range(20):
        a, t = i * 2.39996, math.sqrt((i + .5) / 20)
        x, y = 64 + math.cos(a) * 27 * t, 48 + math.sin(a) * 6 * t - (1 - t) * 8
        I.e(x, y, 6, 4, I.rg('#e8742a', .5, .3), rot=(i * 47) % 180)
    with I.at(64, 83, 1.1):
        a_beans('#f2a04a')(I)


# ======================= стеклянные банки с содержимым =======================
def glass_jar(I, liquid, lid, content, op=.8):
    I.shadow(rx=40)
    d = 'M34 46H94V104Q94 113 84 113H44Q34 113 34 104Z'
    I.p(d, I.cyl(liquid, .4, .3), op)
    with I.clip(d):
        content(I)
    I.p(d, I.cyl(GLASS, .5, .15), .16)
    I.r(39, 52, 4.5, 52, 2.2, '#fff', .55)
    I.r(31, 28, 66, 19, 4, I.cyl(lid, .45, .4))
    I.e(64, 29.5, 31, 2.8, lt(lid, .4))


def cuke(I, x, y, r):
    with I.at(x, y, 1, r):
        I.r(-8, -27, 16, 54, 8, I.cyl('#5a8a1e', .45, .35))
        for k in range(-18, 22, 9):
            I.c(-3 + (k % 2) * 4, k, 1.4, '#a8c85a')


@icon('pickles', 'Pickles')
def ic_pickles(I):
    def c(I):
        for x, r in ((46, -7), (64, 3), (83, 8)):
            cuke(I, x, 81, r)
        for x, y in ((55, 60), (74, 100), (40, 98)):
            I.line(f'M{x} {y}l5 -7M{x} {y}l-5 -6M{x} {y}v-9', '#3f7a24', 1.3)
    glass_jar(I, '#c8d870', '#d8a640', c)


@icon('sauerkraut', 'Sauerkraut')
def ic_sauerkraut(I):
    def c(I):
        for i in range(28):
            x, y = 38 + (i * 23) % 54, 56 + (i * 17) % 54
            I.line(f'M{x - 9} {y}q9 {-9 + (i % 3) * 8} 18 {(i % 5) - 2}', ('#fbf4c8', '#e8dc9a', '#fffbe4')[i % 3], 3.4)
        for x, y in ((46, 66), (74, 80), (58, 98), (84, 62), (50, 86)):
            I.line(f'M{x} {y}l9 3', '#f2801a', 2.4)
    glass_jar(I, '#e8e0a8', '#3f8a3a', c)


@icon('kimchi', 'Kimchi')
def ic_kimchi(I):
    def c(I):
        for i in range(9):
            x, y = 40 + (i * 29) % 50, 62 + (i * 19) % 48
            with I.at(x, y, 1, (i * 61) % 180):
                I.p('M-13 -4C-4 -12 8 -8 13 0C6 2 4 10 -6 8C-14 8 -10 0 -13 -4Z', I.rg(('#e8481a', '#f27a3a', '#c82a12')[i % 3], .45, .25))
                I.line('M-9 -2Q0 -4 9 1', '#fbd0a0', 2, .9)
        for x, y in ((48, 72), (78, 66), (66, 96), (86, 90)):
            I.line(f'M{x} {y}l8 -4', '#4a9a2a', 2.4)
        dots(I, 64, 82, 28, 26, 12, 1.1, '#fbe8c0')
    glass_jar(I, '#b8200e', '#2a2a30', c, .9)


def pesto_jar(I, c, speck, em, lid='#d8a640'):
    jar(I, c, lid, '#fbf6e8', em, glass=True)
    dots(I, 64, 54, 24, 6, 12, 1.6, speck, .95)
    dots(I, 64, 104, 24, 6, 10, 1.5, speck, .95, seed=5)


def e_basil(I):
    for x, y, r in ((0, 3, -90), (-1, 5, -145), (1, 5, -35)):
        leaf(I, x, y, .65, r, '#3f9a2a')
    I.c(8, 7, 3.2, I.rg('#f4e2b0', .5, .3)); I.c(-8, 8, 3.2, I.rg('#f4e2b0', .5, .3))


def e_drytomato(I):
    I.c(-3, 2, 8, I.rg('#c8281a', .5, .35))
    I.p('M2 -8C12 -8 14 4 6 10C8 2 4 -2 2 -8Z', '#8a160e')
    leaf(I, -4, -5, .6, -60, '#3f9a2a')


icon('pesto', 'Pesto')(lambda I: pesto_jar(I, '#5a8a1a', '#c8dc6a', e_basil))
icon('red_pesto', 'Red Pesto')(lambda I: pesto_jar(I, '#b83418', '#f8a85a', e_drytomato, '#3a3a40'))


@icon('capers', 'Capers')
def ic_capers(I):
    def c(I):
        for i in range(20):
            a, t = i * 2.39996, math.sqrt((i + .5) / 20)
            x, y = 64 + math.cos(a) * 24 * t, 86 + math.sin(a) * 26 * t
            I.c(x, y, 6, I.rg('#6a7a1e', .55, .3))
            I.line(f'M{f(x - 3)} {f(y)}q3 -4 6 -1', '#b8c060', 1, .8)
    glass_jar(I, '#d8d8a0', '#8a9098', c, .55)


@icon('pickled_mushrooms', 'Pickled Mushrooms')
def ic_pickled_mushrooms(I):
    def c(I):
        for x, y, r in ((48, 66, -20), (76, 64, 25), (60, 84, 70), (84, 90, -60), (46, 98, 10), (70, 104, -15)):
            with I.at(x, y, 1, r):
                I.p('M-4 0V11Q0 13 4 11V0Z', '#f2e4c0')
                I.p('M-13 1C-13 -13 13 -13 13 1Q0 5 -13 1Z', I.rg('#b8742a', .5, .35))
        dots(I, 64, 82, 26, 26, 8, 1.4, '#3a2a14')
    glass_jar(I, '#e8d8a0', '#c0302a', c, .65)


@icon('pickled_tomatoes', 'Pickled Tomatoes')
def ic_pickled_tomatoes(I):
    def c(I):
        for x, y in ((50, 66), (76, 70), (48, 94), (74, 98), (63, 82)):
            I.c(x, y, 14, I.rg('#e03a22', .5, .3))
            I.hl(x - 5, y - 5, 4, 3)
        I.line('M40 112Q60 80 56 52M56 76l-8 -8M57 70l9 -9', '#4a8a24', 1.8)
    glass_jar(I, '#e8c878', '#3a6fc8', c, .65)


@icon('pickled_beets', 'Pickled Beets')
def ic_pickled_beets(I):
    def c(I):
        for x, y, r in ((50, 62, 0), (78, 68, 30), (58, 82, -25), (80, 96, 10), (46, 100, 40)):
            I.e(x, y, 15, 12, I.rg('#8a0e44', .45, .35), rot=r)
            I.add(f'<ellipse cx="{x}" cy="{y}" rx="8" ry="6" fill="none" stroke="#d8508a" stroke-width="1.4" transform="rotate({r} {x} {y})"/>')
    glass_jar(I, '#c8306a', '#f2f2ee', c, .7)


@icon('salsa', 'Salsa')
def ic_salsa(I):
    I.shadow(rx=50, cy=108)
    I.p('M14 68H114Q110 102 82 110H46Q18 102 14 68Z', I.cyl('#2a3a3a', .4, .35))
    I.e(64, 68, 50, 18, '#16242a')
    I.e(64, 68, 44, 14, I.rg('#d8301a', .35, .25))
    for i in range(22):
        a, t = i * 2.39996, math.sqrt((i + .5) / 22)
        x, y = 64 + math.cos(a) * 36 * t, 66 + math.sin(a) * 10 * t - (1 - t) * 5
        c = ('#f2502a', '#f6f2e0', '#3f9a2a', '#a81408')[i % 4]
        I.p(f'M{f(x - 4)} {f(y)}L{f(x)} {f(y - 4)}L{f(x + 5)} {f(y - 1)}L{f(x + 1)} {f(y + 3)}Z', c)
    I.p('M80 62L108 24L122 56Z', I.rg('#f2c04a', .45, .25))
    dots(I, 103, 46, 8, 8, 5, 1, '#c88a24')


# ======================= джемы =======================
def jam(slug, product, c, art, lid_c):
    @icon(slug, product)
    def d(I):
        jar(I, c, '#e8e2d4', '#fbf6ea', art)
        # тканевая крышка
        I.p('M28 44Q30 30 40 28Q64 20 88 28Q98 30 100 44L92 41L84 47L74 41L64 47L54 41L44 47L36 41Z', I.rg(lid_c, .4, .3))
        I.line('M33 33Q64 41 95 33', '#d8b878', 2.4)
        I.line('M40 28l0 9M52 25v13M64 24v14M76 25v13M88 28v9', lt(lid_c, .45), 1.6, .8)
    return d


def a_strawberry(I):
    I.p('M0 12C-8 6 -12 -2 -10 -6C-6 -10 6 -10 10 -6C12 -2 8 6 0 12Z', I.rg('#e8202c', .5, .3))
    I.p('M-8 -8L-3 -6L0 -12L3 -6L8 -8L4 -3H-4Z', '#3f9a33')
    for x, y in ((-5, -1), (4, -1), (0, 3), (-2, 7), (3, 6)):
        I.c(x, y, .9, '#ffe08a')


def a_blueberry(I):
    for x, y, r in ((-5, 2, 7), (6, 3, 6.5), (1, -6, 6)):
        I.c(x, y, r, I.rg('#3a4ea8', .55, .35))
        I.c(x, y - r * .3, r * .25, '#1a2050')


jam('strawberry_jam', 'Strawberry Jam', '#c8101e', a_strawberry, '#e8404a')
jam('cherry_jam', 'Cherry Jam', '#6a0420', a_cherry, '#8a1a3a')
jam('apricot_jam', 'Apricot Jam', '#f28a0a', a_apricot, '#f2a82a')
jam('blueberry_jam', 'Blueberry Jam', '#2a1a52', a_blueberry, '#4a5ab8')


@icon('orange_marmalade', 'Orange Marmalade')
def ic_marmalade_jar(I):
    jar(I, '#fb9a0a', '#2f6a42', '#fbf6ea', a_mandarin)
    for x, y in ((44, 52), (58, 56), (76, 51), (48, 105), (66, 103), (82, 106)):
        I.line(f'M{x} {y}q5 -4 10 0', '#ffd06a', 2.6)


# ======================= оливки =======================
def olives(I, c, bowl, pit=None, oval=1.0, n=((42, 62, -25), (70, 54, 20), (90, 68, -10), (56, 74, 40))):
    I.shadow(rx=50, cy=108)
    I.p('M14 72H114Q110 104 82 110H46Q18 104 14 72Z', I.cyl(bowl, .4, .3))
    I.e(64, 72, 50, 16, dk(bowl, .2))
    for x, y, r in n:
        I.e(x, y, 17, 17 * .72 / oval, I.rg(c, .5, .4), rot=r)
        if pit:
            with I.at(x, y, 1, r):
                I.e(12, 0, 4, 4.5, dk(c, .45))
                I.e(12.5, 0, 2.6, 3, pit)
        I.hl(x - 6, y - 5, 6, 3.5, -30, .75)


icon('green_olives', 'Green Olives')(lambda I: olives(I, '#8aa01e', '#f2ede2', '#d8341e'))
icon('black_olives', 'Black Olives')(lambda I: olives(I, '#1e1a24', '#f2c44a'))
icon('kalamata_olives', 'Kalamata Olives')(lambda I: olives(I, '#5a1840', '#3a6a8a', oval=1.35, n=((40, 60, -45), (66, 52, 30), (92, 66, -30), (52, 72, 15), (76, 74, 55))))
icon('castelvetrano_olives', 'Castelvetrano Olives')(lambda I: olives(I, '#7ac81e', '#4a2a5a', oval=.82, n=((46, 58, -10), (80, 56, 15), (64, 72, 0))))
