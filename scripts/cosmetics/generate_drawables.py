#!/usr/bin/env python3
"""Convert Huni cosmetics source SVG snippets into Android VectorDrawable XML files.

Run from the repo root: python3 scripts/cosmetics/generate_drawables.py
"""
import os
import re
import sys
import xml.etree.ElementTree as ET

sys.path.insert(0, os.path.dirname(__file__))
from svgpathtools import parse_path  # noqa: E402
from art_hats import HATS, GLASSES, SCENES  # noqa: E402
from art_frames import FRAMES  # noqa: E402
from art_streaks_part1 import STREAKS  # noqa: E402
from art_streaks_part2 import MYTHIC  # noqa: E402

OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "res", "drawable")


def fmt(value):
    text = f"{float(value):.3f}".rstrip("0").rstrip(".")
    if text in ("-0", ""):
        text = "0"
    return text


def round_d(d):
    def repl(match):
        return fmt(match.group(0))
    out = re.sub(r"-?\d+\.?\d*(?:[eE][-+]?\d+)?", repl, d)
    out = re.sub(r"\s+", " ", out).strip()
    return out


def color(value):
    value = value.strip()
    if value == "#fff":
        return "#FFFFFFFF"
    if value == "#fff" or value == "white":
        return "#FFFFFFFF"
    if value.startswith("#") and len(value) == 4:
        value = "#" + "".join(c * 2 for c in value[1:])
    return value.upper()


def parse_svg(body):
    return ET.fromstring("<root>" + body + "</root>")


def collect_gradients(root):
    grads = {}
    for defs in root.iter("defs"):
        for grad in defs:
            if grad.tag != "linearGradient":
                continue
            stops = []
            for stop in grad:
                if stop.tag == "stop":
                    stops.append((float(stop.attrib.get("offset", "0")), color(stop.attrib["stop-color"])))
            grads[grad.attrib["id"]] = stops
    return grads


def gradient_xml(stops, ymin, ymax):
    parts = ["<aapt:attr name=\"android:%s\">"]
    del parts[0]
    out = []
    out.append("<gradient android:type=\"linear\" android:startX=\"0\" android:startY=\"%s\" android:endX=\"0\" android:endY=\"%s\">" % (fmt(ymin), fmt(ymax)))
    for offset, col in stops:
        out.append("<item android:offset=\"%s\" android:color=\"%s\"/>".format(fmt(offset), col))
    out.append("</gradient>")
    return "".join(out)


def paint_attr(name, value, grads, ymin, ymax, indent):
    if value is None or value == "none":
        return ""
    if value.startswith("url(#"):
        grad_id = value[5:-1]
        stops = grads.get(grad_id)
        if stops is None:
            raise ValueError("missing gradient " + grad_id)
        inner = gradient_xml(stops, ymin, ymax)
        return ("\n%s    <aapt:attr name=\"android:%s\">\n%s%s    </aapt:attr>" % (indent, name, "".join("\n%s        " % indent + x if x.startswith("<") else x for x in [inner]), indent))
    return " android:%s=\"%s\"" % (name, color(value))


def gradient_attr_block(name, grad_id, grads, ymin, ymax, indent):
    stops = grads[grad_id]
    lines = []
    lines.append("%s    <aapt:attr name=\"android:%s\">" % (indent, name))
    lines.append("%s        <gradient android:type=\"linear\" android:startX=\"0\" android:startY=\"%s\" android:endX=\"0\" android:endY=\"%s\">" % (indent, fmt(ymin), fmt(ymax)))
    for offset, col in stops:
        lines.append("%s            <item android:offset=\"%s\" android:color=\"%s\"/>" % (indent, fmt(offset), col))
    lines.append("%s        </gradient>" % indent)
    lines.append("%s    </aapt:attr>" % indent)
    return "\n".join(lines)


def element_attrs(el, grads, ymin, ymax, fill_default=None):
    attrs = ""
    fill = el.attrib.get("fill", fill_default)
    stroke = el.attrib.get("stroke")
    fill_opacity = el.attrib.get("fill-opacity")
    stroke_opacity = el.attrib.get("stroke-opacity")
    fill_alpha = ""
    stroke_alpha = ""
    if fill_opacity is not None:
        fill_alpha = " android:fillAlpha=\"%s\"" % fmt(fill_opacity)
    if stroke_opacity is not None:
        stroke_alpha = " android:strokeAlpha=\"%s\"" % fmt(stroke_opacity)
    fill_block = ""
    if fill and fill.startswith("url(#"):
        fill_block = gradient_attr_block("fillColor", fill[5:-1], grads, ymin, ymax, "")
    elif fill and fill != "none":
        attrs += " android:fillColor=\"%s\"" % color(fill)
    stroke_block = ""
    if stroke and stroke.startswith("url(#"):
        stroke_block = gradient_attr_block("strokeColor", stroke[5:-1], grads, ymin, ymax, "")
    elif stroke and stroke != "none":
        attrs += " android:strokeColor=\"%s\"" % color(stroke)
    if stroke and stroke != "none":
        sw = el.attrib.get("stroke-width", "1")
        attrs += " android:strokeWidth=\"%s\"" % fmt(sw)
        cap = el.attrib.get("stroke-linecap")
        if cap:
            attrs += " android:strokeLineCap=\"%s\"" % cap
        join = el.attrib.get("stroke-linejoin")
        if join:
            attrs += " android:strokeLineJoin=\"%s\"" % join
    attrs += fill_alpha + stroke_alpha
    return attrs, fill_block, stroke_block


def circle_path(cx, cy, r):
    return "M{},{} a{},{} 0 1,0 {},0 a{},{} 0 1,0 {},0".format(
        fmt(cx - r), fmt(cy), fmt(r), fmt(r), fmt(2 * r), fmt(r), fmt(r), fmt(-2 * r)
    )


def render_element(el, grads, mirrored, out, depth=1):
    indent = "    " * depth
    tag = el.tag
    if tag == "defs":
        return
    if tag == "g":
        transform = el.attrib.get("transform", "")
        if "matrix(-1 0 0 1 100 0)" in transform:
            for child in el:
                render_element(child, grads, True, out, depth)
        else:
            for child in el:
                render_element(child, grads, mirrored, out, depth)
        return
    if tag == "rect":
        x = float(el.attrib.get("x", 0))
        y = float(el.attrib.get("y", 0))
        w = float(el.attrib["width"])
        h = float(el.attrib["height"])
        if mirrored:
            x = 100 - x - w
        attrs, fill_block, stroke_block = element_attrs(el, grads, y, y + h)
        d = "M{},{} h{} v{} h{} Z".format(fmt(x), fmt(y), fmt(w), fmt(h), fmt(-w))
        out.append("%s<path%s android:pathData=\"%s\"/>" % (indent, attrs, d))
        return
    if tag not in ("path", "circle"):
        raise ValueError("unsupported element " + tag)
    if tag == "path":
        d = el.attrib["d"]
        path = parse_path(d)
        if mirrored:
            path = path.scaled(-1, 1, origin=50 + 0j)
            d = path.d()
        d = round_d(d)
        bbox = path.bbox()
        ymin, ymax = bbox[2], bbox[3]
        attrs, fill_block, stroke_block = element_attrs(el, grads, ymin, ymax)
        if fill_block or stroke_block:
            out.append("%s<path%s android:pathData=\"%s\">" % (indent, attrs, d))
            if fill_block:
                out.append("%s    <aapt:attr name=\"android:fillColor\">" % indent)
                out.append(inner_gradient_block(el.attrib["fill"][5:-1], grads, ymin, ymax, indent + "        "))
                out.append("%s    </aapt:attr>" % indent)
            if stroke_block:
                out.append("%s    <aapt:attr name=\"android:strokeColor\">" % indent)
                out.append(inner_gradient_block(el.attrib["stroke"][5:-1], grads, ymin, ymax, indent + "        "))
                out.append("%s    </aapt:attr>" % indent)
            out.append("%s</path>" % indent)
        else:
            out.append("%s<path%s android:pathData=\"%s\"/>" % (indent, attrs, d))
        return
    # circle
    cx = float(el.attrib["cx"])
    cy = float(el.attrib["cy"])
    r = float(el.attrib["r"])
    if mirrored:
        cx = 100 - cx
    ymin, ymax = cy - r, cy + r
    attrs, fill_block, stroke_block = element_attrs(el, grads, ymin, ymax)
    d = circle_path(cx, cy, r)
    if fill_block or stroke_block:
        out.append("%s<path%s android:pathData=\"%s\">" % (indent, attrs, d))
        if fill_block:
            out.append("%s    <aapt:attr name=\"android:fillColor\">" % indent)
            out.append(inner_gradient_block(el.attrib["fill"][5:-1], grads, ymin, ymax, indent + "        "))
            out.append("%s    </aapt:attr>" % indent)
        if stroke_block:
            out.append("%s    <aapt:attr name=\"android:strokeColor\">" % indent)
            out.append(inner_gradient_block(el.attrib["stroke"][5:-1], grads, ymin, ymax, indent + "        "))
            out.append("%s    </aapt:attr>" % indent)
        out.append("%s</path>" % indent)
    else:
        out.append("%s<path%s android:pathData=\"%s\"/>" % (indent, attrs, d))


def inner_gradient_block(grad_id, grads, ymin, ymax, indent):
    if isinstance(indent, int):
        indent = "    " * indent
    stops = grads[grad_id]
    lines = ["%s<gradient android:type=\"linear\" android:startX=\"0\" android:startY=\"%s\" android:endX=\"0\" android:endY=\"%s\">" % (indent, fmt(ymin), fmt(ymax))]
    for offset, col in stops:
        lines.append("%s    <item android:offset=\"%s\" android:color=\"%s\"/>" % (indent, fmt(offset), col))
    lines.append("%s</gradient>" % indent)
    return "\n".join(lines)


VIEWBOX = {
    "hat": (112, 122, 6, 18),
    "glasses": (100, 100, 0, 0),
    "frame": (148, 148, 24, 24),
    "streak": (148, 148, 24, 24),
    "bg": (360, 640, 0, 0),
}


def write_drawable(res_id, body, kind, size_dp=None):
    width, height, tx, ty = VIEWBOX[kind]
    root = parse_svg(body)
    grads = collect_gradients(root)
    paths = []
    for child in root:
        render_element(child, grads, False, paths, depth=2)
    w_dp = size_dp if size_dp is not None else width
    h_dp = size_dp if size_dp is not None else height
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    xmlns:aapt="http://schemas.android.com/aapt"',
        '    android:width="%sdp" android:height="%sdp"' % (fmt(w_dp), fmt(h_dp)),
        '    android:viewportWidth="%s" android:viewportHeight="%s">' % (fmt(width), fmt(height)),
        '    <group android:translateX="%s" android:translateY="%s">' % (fmt(tx), fmt(ty)),
    ]
    lines.extend(paths)
    lines.append('    </group>')
    lines.append('</vector>')
    out_path = os.path.join(OUT_DIR, "cos_%s.xml" % res_id)
    with open(out_path, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines) + "\n")
    return out_path


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    count = 0
    for item_id, (name, body) in HATS.items():
        write_drawable(item_id, body, "hat", 100)
        count += 1
    for item_id, (name, body) in GLASSES.items():
        write_drawable(item_id, body, "glasses", 100)
        count += 1
    for item_id, (name, body) in FRAMES.items():
        write_drawable(item_id, body, "frame", 100)
        count += 1
    for item_id, (name, days, trophy, body) in STREAKS.items():
        write_drawable(item_id, body, "streak", 100)
        count += 1
    write_drawable(MYTHIC[0] and "streak_mythic", MYTHIC[3], "streak", 100)
    count += 1
    for item_id, (name, body) in SCENES.items():
        write_drawable(item_id, body, "bg")
        count += 1
    print("wrote", count, "drawables to", os.path.normpath(OUT_DIR))


if __name__ == "__main__":
    main()
