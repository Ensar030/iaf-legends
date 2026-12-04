"""One-off: rewrites the unicorn walk and run clips with a smoother gait (leg lift, body bob, neck nod)."""
import json, math
P = "src/main/resources/assets/iaf_legends/animations/entity/unicorn.animation.json"
d = json.load(open(P))

def gait(length, swing, lift, bob, nod, steps=8):
    legs = {"leg_front_right": 0.0, "leg_back_left": 0.0, "leg_front_left": 0.5, "leg_back_right": 0.5}
    bones = {}
    for name, ph in legs.items():
        rot, pos = {}, {}
        for i in range(steps + 1):
            t = i / steps
            th = 2 * math.pi * (t + ph)
            key = "%.4f" % (t * length)
            rot[key] = {"post": [str(round(-swing * math.cos(th) * -1 * -1, 2)), "0", "0"], "lerp_mode": "catmullrom"}
            pos[key] = {"post": ["0", str(round(lift * max(0.0, math.sin(th)), 2)), "0"], "lerp_mode": "catmullrom"}
        bones[name] = {"rotation": rot, "position": pos}
    body, neck, tail = {}, {}, {}
    for i in range(steps + 1):
        t = i / steps
        key = "%.4f" % (t * length)
        body[key] = {"post": [str(round(bob * 0.5 * math.sin(4 * math.pi * t), 2)), "0", "0"], "lerp_mode": "catmullrom"}
        neck[key] = {"post": [str(round(nod * math.sin(4 * math.pi * t + 1.2), 2)), "0", "0"], "lerp_mode": "catmullrom"}
        tail[key] = {"post": ["5", "0", str(round(4 * math.sin(2 * math.pi * t), 2))], "lerp_mode": "catmullrom"}
    bones["body"] = {"rotation": body,
                     "position": {("%.4f" % (i / steps * length)): {"post": ["0", str(round(bob * math.cos(4 * math.pi * i / steps), 2)), "0"], "lerp_mode": "catmullrom"} for i in range(steps + 1)}}
    bones["neck"] = {"rotation": neck}
    bones["tail"] = {"rotation": tail}
    return {"loop": True, "animation_length": length, "bones": bones}

d["animations"]["animation.unicorn.walk"] = gait(1.0, 26, 1.6, 0.5, 3)
d["animations"]["animation.unicorn.run"] = gait(0.5, 40, 3.0, 0.9, 5)
json.dump(d, open(P, "w"), indent="\t")
