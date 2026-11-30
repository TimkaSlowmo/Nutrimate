"""Иконки продуктов, добавленных вместе с этим набором (экзотика, грибы, травы, пряности, тренды)."""
import math
from iconlib import *  # noqa: F401,F403
from icons_b import dots, leaf
from icons_k import egg
from icons_j import plate


@icon('tamarind', 'Tamarind')
def ic_tamarind(I):
    I.shadow(rx=50)
    for x, y, r in ((62, 46, -18), (68, 74, 14)):
        with I.at(x, y, 1, r):
            I.p('M-46 4C-46 -10 -30 -14 -20 -8C-10 -18 6 -14 12 -8C22 -16 46 -10 46 4C44 16 28 16 20 10C10 18 -6 16 -12 10C-24 18 -44 16 -46 4Z', I.rg('#a8682e', .4, .4))
            I.line('M-45 -1l-9 -7', '#6a4a22', 3)
            dots(I, 0, 0, 36, 7, 14, 1.2, '#6a3a14', .7)
            I.hl(-18, -5, 18, 2.6, -3, .55)
    with I.at(54, 98, 1, -6):
        I.p('M-28 0C-24 -12 -8 -8 0 -6C12 -14 30 -6 28 2C16 12 -18 12 -28 0Z', '#c89458')
        for x2 in (-14, 2, 17):
            I.e(x2, 0, 8.5, 7, I.rg('#4a1c0a', .45, .35))
            I.hl(x2 - 2.5, -2.5, 3, 2, -30, .75)


@icon('noni', 'Noni')
def ic_noni(I):
    I.shadow(rx=42)
    with I.at(64 * (1 - .88), 116 * (1 - .88), .88):
        leaf(I, 62, 30, 2.4, -160, '#2f7a24')
        leaf(I, 66, 28, 2.0, -18, '#3f9a2a')
        d = 'M50 28C64 20 74 28 80 34C94 36 100 50 96 60C104 74 96 88 86 94C80 112 56 114 44 102C30 98 22 82 30 70C24 56 30 40 40 38C42 32 46 30 50 28Z'
        I.p(d, I.rg('#d8e27a', .5, .35))
        with I.clip(d):
            for i in range(22):
                a, t = i * 2.39996, math.sqrt((i + .5) / 22)
                x, y = 63 + math.cos(a) * 34 * t, 68 + math.sin(a) * 38 * t
                I.e(x, y, 7, 6.4, '#eaf29a', .55)
                I.c(x + .8, y + .8, 2.2, '#6a6a22')
        I.hl(46, 50, 10, 7)


@icon('white_sapote', 'White Sapote')
def ic_white_sapote(I):
    I.shadow(rx=50)
    I.p('M80 26C106 24 116 48 110 66C104 86 84 90 70 78C58 66 56 30 80 26Z', I.rg('#b8d04a', .5, .35))
    I.line('M80 27q-1 -8 5 -12', '#6a4a1e', 3.5)
    I.hl(80, 40, 10, 7)
    I.e(50, 78, 40, 32, '#a8c038', rot=-12)
    I.e(50, 77, 35.5, 27.5, I.rg('#fcf6d8', .35, .15), rot=-12)
    for x, y, r in ((38, 76, 20), (56, 70, -30), (54, 90, 70)):
        I.e(x, y, 9, 5.4, I.rg('#d8c28a', .45, .35), rot=r)
    I.hl(34, 64, 8, 4, -30, .8)


@icon('maqui_berries', 'Maqui Berries')
def ic_maqui(I):
    I.shadow(rx=46)
    with I.at(64 * (1 - .88), 116 * (1 - .88), .88):
        I.line('M18 28Q52 30 66 58Q76 80 98 92M50 40Q44 62 36 74M70 64Q86 56 94 44', '#8a2a3a', 3.2)
        leaf(I, 46, 36, 2.1, -50, '#2f7a2a'); leaf(I, 76, 62, 2.0, 2, '#3f9230'); leaf(I, 34, 32, 1.6, 150, '#2f7a2a')
        for x, y in ((36, 76), (50, 70), (28, 90), (44, 90), (62, 82), (56, 100), (76, 94), (96, 90), (94, 46), (82, 104), (40, 104)):
            I.c(x, y, 9, I.rg('#34164e', .6, .35))
            I.c(x + 2, y + 4, 1.4, '#12061e')
            I.hl(x - 3, y - 3.5, 3, 2, -35, .8)


@icon('cordyceps', 'Cordyceps Mushrooms')
def ic_cordyceps(I):
    I.shadow(rx=44)
    for i, (x, h, lean) in enumerate(((30, 50, -14), (42, 70, -12), (52, 56, -2), (64, 82, 0), (76, 62, 6), (87, 74, 14), (99, 48, 16), (58, 40, -8), (80, 38, 8))):
        d = f'M{f(64 + (x - 64) * .35)} 104Q{x} {104 - h * .5} {x + lean} {104 - h}'
        I.line(d, '#e87808', 6)
        I.line(d, '#fbaa1e', 3.4)
        I.e(x + lean, 104 - h - 3, 4.4, 8, I.rg('#fb8a0a', .55, .3), rot=lean * 1.5)
    I.e(64, 105, 24, 7, I.rg('#d8c090', .45, .35))


@icon('bamboo_fungus', 'Bamboo Fungus')
def ic_bamboo_fungus(I):
    I.shadow(rx=40)
    I.p('M54 38Q52 70 56 106Q64 112 72 106Q76 70 74 38Z', I.cyl('#f6f0dc', .5, .22))
    d = 'M50 40C40 62 26 82 22 98Q34 106 44 98Q54 108 64 100Q74 108 84 98Q94 106 106 98C102 82 88 62 78 40Z'
    I.p(d, '#fffdf4', .5)
    with I.clip(d):
        for k in range(-7, 8):
            I.line(f'M{64 + k * 3} 40L{64 + k * 16} 110', '#fffdf2', 2.2)
        for y, w in ((56, 18), (68, 26), (80, 34), (91, 42)):
            I.line(f'M{64 - w} {y}' + 'q5 6 10 0' * int(w / 5), '#fffdf2', 2.2)
    I.p('M46 40C44 20 56 12 64 12C72 12 84 20 82 40Q64 48 46 40Z', I.rg('#6a7a3a', .45, .4))
    dots(I, 64, 28, 14, 10, 10, 2, '#2e3a14', .85)
    I.e(64, 13, 5, 2.6, '#f6f0dc')
    I.hl(54, 22, 6, 4)


@icon('wine_cap_mushrooms', 'Wine Cap Mushrooms')
def ic_wine_cap(I):
    I.shadow(rx=46)
    for x, y, k, r in ((86, 64, .86, 14), (48, 68, 1.12, -9)):
        with I.at(x, y, k, r):
            I.p('M-10 0C-12 16 -15 30 -9 37Q0 42 9 37C15 30 12 16 10 0Z', I.cyl('#f2ead4', .45, .3))
            I.p('M-17 12Q0 8 17 12L13 19Q0 14 -13 19Z', '#d8c8a0')
            I.p('M-32 2C-32 -20 -16 -31 0 -31C16 -31 32 -20 32 2Q0 10 -32 2Z', I.rg('#8a1e34', .45, .4))
            I.p('M-30 3Q0 10 30 3Q0 16 -30 3Z', '#8a7a8a')
            I.hl(-11, -18, 10, 5, -22, .65)


def serrated(I, x, y, k, rot, c, tails=False):
    with I.at(x, y, k, rot):
        d = 'M0 0L5 -7L8 -6L11 -12L14 -11L18 -15L21 -13L36 -8L30 -2L32 1L26 4L27 7L19 6L18 10L11 7L8 9Z'
        I.p(d, I.rg(c, .4, .35))
        I.line('M1 0L32 -6M10 -2l5 -7M18 -4l5 -6M12 -2l5 6M21 -4l5 5', lt(c, .35), .8, .85)
        if tails:
            I.line('M4 5q-1 9 -8 11M3 -4q-6 -4 -5 -11', c, 1.2)


@icon('jute_leaves', 'Jute Leaves')
def ic_jute(I):
    I.shadow(rx=42)
    with I.at(64 * (1 - .86), 116 * (1 - .86), .86):
        I.line('M60 112Q64 80 62 34M62 96Q46 78 36 68M63 84Q80 70 92 62M62 62Q50 50 40 42M63 52Q74 42 84 36', '#5a7a24', 3)
        for x, y, k, r, c in ((62, 36, 1.0, -92, '#3f8a2a'), (40, 42, 1.0, -150, '#2f7a24'), (84, 36, 1.0, -35, '#4a9a2e'),
                              (36, 68, 1.1, 178, '#4a9a2e'), (92, 62, 1.05, -8, '#2f7a24'), (62, 74, .9, -130, '#58a834')):
            serrated(I, x, y, k, r, c, True)
        I.r(53, 96, 17, 8, 3, I.cyl('#c8a46a', .4, .3))


@icon('hop_shoots', 'Hop Shoots')
def ic_hop_shoots(I):
    I.shadow(rx=42)
    for x, x2, y2, s in ((52, 24, 38, -1), (59, 50, 20, -1), (68, 78, 22, 1), (76, 104, 44, 1)):
        d = f'M{x} 112C{x - 6 * s} 80 {x2 - 10 * s} 66 {x2} {y2}q{5 * s} -10 {13 * s} -5q{4 * s} 7 {-3 * s} 9'
        I.line(d, '#8a5a7a', 6.5)
        I.line(d, '#c8dc9a', 3.4)
        for dx, dy in ((-2 * s, 5),):
            leaf(I, x2 + dx, y2 + 6 + dy, .55, -90 - 55 * s, '#6a9a34')
            leaf(I, x2 + dx, y2 + 8 + dy, .5, -90 + 55 * s, '#7a4a6a')
    I.r(50, 92, 30, 9, 4, I.cyl('#c8a46a', .4, .3))


@icon('salad_burnet', 'Salad Burnet')
def ic_burnet(I):
    I.shadow(rx=44)
    for x2, y2 in ((24, 40), (64, 16), (104, 40)):
        I.line(f'M64 112Q{(64 + x2) / 2} 66 {x2} {y2}', '#8a4a3a', 2.2)
        for t in (.45, .72, 1.0):
            bx = (1 - t) ** 2 * 64 + 2 * t * (1 - t) * (64 + x2) / 2 + t * t * x2
            by = (1 - t) ** 2 * 112 + 2 * t * (1 - t) * 66 + t * t * y2
            for s in ((-1, 1) if t < 1 else (0,)):
                cx, cy = bx + s * 10, by + abs(s) * 2
                pts = []
                for i in range(16):
                    a = i * math.pi / 8
                    rr = 9.5 if i % 2 == 0 else 7.4
                    pts.append(f'{f(cx + math.cos(a) * rr)} {f(cy + math.sin(a) * rr)}')
                I.p('M' + 'L'.join(pts) + 'Z', I.rg('#5a9a4a', .45, .3))
                I.line(f'M{f(cx - 4)} {f(cy + 3)}L{f(cx + 3)} {f(cy - 4)}', '#c8e4b0', .9, .8)


@icon('culinary_lavender', 'Culinary Lavender')
def ic_lavender(I):
    I.shadow(rx=36)
    with I.at(64 * (1 - .88), 116 * (1 - .88), .88):
        for x2, y2 in ((28, 32), (46, 16), (66, 12), (86, 20), (101, 38)):
            I.line(f'M{f(64 + (x2 - 64) * -.12)} 112Q64 86 {x2} {y2 + 20}', '#6a8a4a', 2.4)
            ang = (x2 - 64) * .55
            with I.at(x2, y2 + 20, 1, ang):
                for k in range(4):
                    y = -k * 7.6
                    I.e(-3.2, y, 3.2, 4.6, I.rg('#8a5ac8', .5, .3), rot=-28)
                    I.e(3.2, y - 2, 3.2, 4.6, I.rg('#7a4ab8', .5, .3), rot=28)
                I.e(0, -31, 2.6, 4.5, '#a87ae0')
        I.r(53, 87, 22, 9, 4, I.cyl('#e8d4a0', .4, .3))


@icon('green_peppercorns', 'Green Peppercorns')
def ic_green_pepper(I):
    I.shadow(rx=46)
    leaf(I, 70, 30, 2.1, -6, '#3f8a2a')
    I.line('M70 20Q70 40 56 58Q46 76 46 104M66 36Q86 56 86 90', '#6a8a2a', 3)
    for x, y in ((56, 40), (44, 54), (62, 56), (50, 68), (36, 70), (56, 84), (40, 86), (48, 100), (76, 52), (88, 64), (76, 70), (90, 80), (80, 90)):
        I.c(x, y, 8.6, I.rg('#7ab82a', .55, .38))
        I.hl(x - 3, y - 3, 3, 2, -35, .8)


@icon('tonka_beans', 'Tonka Beans')
def ic_tonka(I):
    I.shadow(rx=48)
    for x, y, r in ((44, 56, -38), (80, 62, 30), (60, 88, 80)):
        with I.at(x, y, 1, r):
            d = 'M0 -31C11 -26 16 -6 14 8C12 22 6 30 -1 30C-10 29 -15 18 -14 4C-13 -12 -8 -27 0 -31Z'
            I.p(d, I.rg('#2e1c18', .35, .45))
            I.line('M-4 -23Q-9 -8 -3 2T-6 22M4 -20Q9 -6 4 6T6 22M0 -12Q3 0 -1 14', '#8a6a5a', 1.5, .85)
            dots(I, 0, 0, 10, 22, 9, .9, '#e8e0d4', .75)
            I.hl(-7, -12, 3.5, 10, 15, .45)


@icon('pumpkin_spice', 'Pumpkin Spice')
def ic_pumpkin_spice(I):
    from icons_l import a_pumpkin
    shaker(I, '#b8601e', '#e8700a', None, fill=.82)
    I.e(64, 82, 18, 17, '#fbf0dc')
    with I.at(64, 80, 1.2):
        a_pumpkin(I)
    I.line('M36 108L56 98', '#7a3a14', 6)
    I.line('M37 106L55 97', '#c8743a', 2)


@icon('protein_powder', 'Protein Powder')
def ic_protein(I):
    I.shadow(rx=50)
    I.p('M20 40V104Q20 112 32 112H78Q90 112 90 104V40Z', I.cyl('#2a2e38', .4, .4))
    I.p('M20 58H90V94H20Z', I.cyl('#1f9ad8', .4, .3))
    I.r(17, 24, 76, 18, 5, I.cyl('#d8282e', .45, .4))
    I.e(55, 25.5, 36, 3, '#f2706a')
    I.p('M60 61L44 79H54L48 92L68 72H57Z', '#fbe02a')
    I.r(25, 45, 4, 60, 2, '#fff', .3)
    I.p('M76 90Q76 112 96 112Q114 112 114 90Z', I.cyl('#f2f4f6', .5, .25))
    I.e(95, 90, 19, 6, '#c8ccd2')
    I.p('M78 89C82 76 92 74 98 76C106 76 112 82 112 89Q95 97 78 89Z', I.rg('#ecd0a0', .45, .25))
    I.line('M110 88L121 68', '#e4e8ec', 6)


@icon('maca_powder', 'Maca Powder')
def ic_maca(I):
    def em(I):
        I.p('M-9 -4C-11 4 -4 8 -1 9L1 14L2 9C7 8 12 3 9 -4C5 -9 -5 -9 -9 -4Z', I.rg('#e8c488', .5, .35))
        I.line('M-5 0q5 2 10 0M-3 4q3 1 6 0', '#a87a42', .9)
        for a, r in ((-5, -125), (0, -90), (5, -55)):
            leaf(I, a * .4, -7, .5, r, '#4a8a2a')
    pouch(I, '#c8a06a', None, window='#e8cc92')
    I.c(64, 59, 18, '#fbf4e4')
    with I.at(64, 59, 1.15):
        em(I)


@icon('peanut_sauce', 'Peanut Sauce')
def ic_peanut_sauce(I):
    from icons_l import em_peanut
    I.shadow(rx=50, cy=108)
    I.p('M14 68H114Q110 102 82 110H46Q18 102 14 68Z', I.cyl('#2f6a5a', .4, .35))
    I.e(64, 68, 50, 18, '#1c463a')
    I.e(64, 68, 44, 14, I.rg('#c8761e', .4, .25))
    I.line('M34 70q8 -10 24 -6t26 -4', '#f2b45a', 4, .9)
    for x, y in ((46, 64), (78, 74), (62, 75)):
        I.p(f'M{x - 4} {y}L{x} {y - 4}L{x + 5} {y}L{x} {y + 3}Z', '#f4d49a')
    dots(I, 68, 66, 24, 7, 7, 1.3, '#c8200e')
    for x, y, r in ((92, 38, 25), (34, 40, -35)):
        with I.at(x, y, 1.25, r):
            em_peanut(I)


@icon('mango_chutney', 'Mango Chutney')
def ic_chutney(I):
    def c(I):
        for i in range(18):
            x, y = 40 + (i * 23) % 50, 56 + (i * 17) % 52
            I.p(f'M{x - 7} {y - 3}L{x + 3} {y - 7}L{x + 8} {y + 2}L{x - 2} {y + 7}Z', I.rg('#fbb21a', .45, .25))
        dots(I, 64, 82, 28, 28, 16, 1.2, '#4a1a0a')
        for x, y in ((46, 72), (80, 96), (74, 62)):
            I.line(f'M{x} {y}q5 -3 9 1', '#c82a12', 2.4)
    from icons_l import glass_jar
    glass_jar(I, '#d8700a', '#8a1e2a', c, .95)
    I.e(64, 80, 21, 17, '#fbf4e4')
    I.p('M52 82C50 70 66 66 74 72C82 80 74 92 64 92C58 92 53 88 52 82Z', I.rg('#fb9a1a', .5, .3))
    I.p('M64 70C70 70 76 74 76 80C72 76 66 74 60 74Z', '#d8301a', .75)
    leaf(I, 63, 71, .8, -140, '#3f8a2a')


@icon('salted_egg_yolks', 'Salted Egg Yolks')
def ic_salted_yolks(I):
    plate(I, '#2a3446')
    with I.at(46, 66, 1, -14):
        I.e(0, 0, 28, 33, '#e4f0ec')
        I.e(0, 0, 24, 29, I.rg('#fdfcf4', .25, .12))
        I.c(0, 5, 15, I.rg('#f2720a', .45, .3))
        I.hl(-5, -1, 5, 4)
    for x, y, r in ((84, 74, 15), (70, 94, 13), (98, 93, 11)):
        I.c(x, y, r, I.rg('#fb8a0a', .5, .35))
        I.hl(x - r * .35, y - r * .4, r * .35, r * .25)
        dots(I, x, y + 3, r * .6, r * .4, 5, 1, '#ffd060', .85)


@icon('century_eggs', 'Century Eggs')
def ic_century(I):
    plate(I, '#f2ede4')
    for x, y, r in ((42, 66, -22), (84, 62, 24), (64, 88, 4)):
        with I.at(x, y, .9, r):
            I.e(0, 0, 26, 31, '#2a1608')
            I.e(0, 0, 23.5, 28.5, I.rg('#7a3a0e', .45, .35))
            I.e(0, 3, 15, 17, I.rg('#5a6a42', .4, .35))
            I.e(0, 4, 8, 9, I.rg('#2e3a30', .35, .3))
            for a in (20, 140, 250):
                with I.at(0, 0, 1, a):
                    I.line('M0 -25l0 6M-3 -23l3 3l3 -3', '#e8c488', .9, .75)
            I.hl(-10, -13, 7, 5, -30, .8)
