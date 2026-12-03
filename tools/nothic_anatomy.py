"""Shared adult nothic proportions: small cyclopean head, hunched back and long limbs."""

EYE_PIVOT = (0, 25, -7.5)
TORSO_PIVOT = (0, 16, 2)


def assemble_nothic(model, *, armor="armor"):
    def box(bone, origin, size, style):
        model.box(bone, origin, size, armor if style == "armor" else style)

    def spine(parent, name, pivot, length, rotation, width=3):
        bone = model.bone(name, pivot, parent, rotation)
        x, y, z = pivot
        box(bone, (x - width / 2, y - 1, z - width / 2), (width, 3, width), "horn")
        box(bone, (x - 1, y + 1, z - 1), (2, length - 1, 2), "horn")
        box(bone, (x - .5, y + length - 1, z - .5), (1, 2, 1), "scar")

    body = model.bone("body", (0, 14, 2), None)
    box(body, (-5, 11, -1), (10, 6, 8), "hide")
    box(body, (-4, 16, -1), (8, 5, 7), "muscle")
    torso = model.bone("torso", TORSO_PIVOT, "body")
    box(torso, (-6, 18, -3), (12, 8, 9), "hide")
    box(torso, (-8, 22, -2), (16, 5, 9), "muscle")
    box(torso, (-6, 25, 0), (12, 6, 8), "hide")
    box(torso, (-4, 29, 1), (8, 3, 7), "armor")
    box(torso, (-1.5, 19, 7), (3, 10, 2), "armor")
    for y in (19, 23, 27):
        box(torso, (-2, y, 8), (4, 2, 2), "armor")
        box(torso, (-.5, y, 9.1), (1, 2, 1), "scar")
    for side in (-1, 1):
        rib = model.bone(f"rib_{side}", (side * 3, 21, -2), "torso", (0, 0, side * 12))
        box(rib, (side * 3 - 2, 19, -3), (4, 5, 2), "muscle")
        spine("torso", f"flank_spine_{side}", (side * 5, 25, 6), 4, (44, 0, -side * 48))
    for index, (y, z, length, lean) in enumerate(((18, 9, 3, 70), (23, 9, 4, 61),
                                                 (27, 8, 5, 48), (30, 6, 4, 36))):
        spine("torso", f"back_spine_{index}", (0, y, z), length, (lean, 0, 0))

    # The head is nine pixels wide against sixteen-pixel shoulders. Its eye
    # remains large within a smaller skull, as in the nothic's source anatomy.
    head = model.bone("head", EYE_PIVOT, "torso")
    box(head, (-4, 22, -6), (8, 7, 6), "hide")
    box(head, (-3, 28, -5), (6, 2, 5), "armor")
    box(head, (-4.5, 22, -7), (9, 7, 2), "socket")
    box(head, (-3.5, 22.5, -7.5), (7, 5, 1), "eye")
    box(head, (-4.5, 27, -7.8), (9, 2, 2), "armor")
    box(head, (-4.5, 22, -7.5), (1, 5, 2), "hide")
    box(head, (3.5, 22, -7.5), (1, 5, 2), "hide")
    box(head, (-3.5, 21.5, -7.5), (7, 1, 2), "hide")
    box(head, (-3, 19.5, -6.9), (6, 3, 2), "mouth")
    jaw = model.bone("jaw", (0, 22, -4.5), "head")
    box(jaw, (-3, 19, -6.7), (6, 2, 4), "hide")
    box(jaw, (-2, 18.5, -6.2), (4, 1, 3), "armor")
    for index, x in enumerate((-2.5, -.5, 1.5)):
        box(head, (x, 20.5 - index % 2, -7), (1, 2 + index % 2, 1), "fang")
        box(jaw, (x + .4, 20, -7), (1, 1, 1), "fang")
    upper = model.bone("upper_lid", (0, 27.5, -7.7), "head")
    box(upper, (-3.5, 24.5, -7.9), (7, 3, 1), "lid")
    lower = model.bone("lower_lid", (0, 22.5, -7.7), "head")
    box(lower, (-3.5, 22.5, -7.88), (7, 2, 1), "lid")
    for side in (-1, 1):
        spine("head", f"temple_spine_{side}", (side * 3, 28, -1), 3, (40, 0, -side * 28), 2)

    for side, prefix in ((1, "left"), (-1, "right")):
        arm = model.bone(prefix + "_arm", (side * 7, 24, 1), "torso", (6, 0, side * 13))
        box(arm, (side * 7 - 2.5, 15, -1.5), (5, 10, 6), "muscle")
        box(arm, (side * 7 - 3, 22, -2), (6, 4, 7), "armor")
        spine(prefix + "_arm", prefix + "_shoulder_spine", (side * 8, 25, 3), 3,
              (45, 0, -side * 48), 2)
        forearm = model.bone(prefix + "_forearm", (side * 7, 15, 0), prefix + "_arm", (18, 0, side * 5))
        box(forearm, (side * 7 - 2, 6, -2), (4, 9, 5), "hide")
        box(forearm, (side * 7 - 2.5, 9, 1), (5, 6, 2), "armor")
        box(forearm, (side * 7 - .5, 8, -2.2), (1, 5, 1), "scar")
        hand = model.bone(prefix + "_hand", (side * 7, 6, -1), prefix + "_forearm", (-24, 0, -side * 5))
        box(hand, (side * 7 - 2.5, 2, -4), (5, 4, 5), "hide")
        box(hand, (side * 7 - 2.5, 4, -4.3), (5, 2, 1), "armor")
        for finger in range(3):
            x = side * 7 - 2 + finger * 1.5
            box(hand, (x, .5 + finger % 2, -5), (1, 3, 2), "hide")
            box(hand, (x, -.5 + finger % 2, -6), (1, 2, 2), "fang")
        thumb = model.bone(prefix + "_thumb", (side * 7 - side * 2, 4, -1.5), prefix + "_hand",
                           (0, 0, -side * 35))
        box(thumb, (side * 7 - side * 3.5 - .5, 1, -3), (2, 3, 2), "hide")
        leg = model.bone(prefix + "_leg", (side * 4, 14, 3), "body", (24, 0, side * 14))
        box(leg, (side * 4 - 2.5, 7, .5), (5, 8, 6), "muscle")
        box(leg, (side * 4 - 2.5, 6, 0), (5, 3, 6), "armor")
        shin = model.bone(prefix + "_shin", (side * 4, 7, 2), prefix + "_leg", (-32, 0, -side * 8))
        box(shin, (side * 4 - 1.5, 1, .5), (3, 6, 4), "hide")
        foot = model.bone(prefix + "_foot", (side * 4, 1, 2), prefix + "_shin", (8, 0, -side * 6))
        box(foot, (side * 4 - 2, -1.2, -1), (4, 3, 6), "hide")
        for toe in range(2):
            box(foot, (side * 4 - 2 + toe * 2.5, -1.2, -3), (1, 3, 3), "fang")
