"""Generate an AsciiDoc catalogue of libvips operations as exposed by vips-ffm's VImage.

usage: python3 -I gen_ops.py <VImage.java> <libvips/libvips dir> <out.asciidoc>
"""
import os
import re
import sys
from collections import defaultdict

vimage_path, libvips_dir, out_path = sys.argv[1:4]

# --- libvips: nickname -> category (source directory), untrusted flag (file level) ---
category = {}
untrusted = {}
cond_untrusted = {}
for root, _, files in os.walk(libvips_dir):
    for fn in files:
        if not fn.endswith((".c", ".cpp")):
            continue
        p = os.path.join(root, fn)
        with open(p, encoding="utf-8", errors="replace") as f:
            src = f.read()
        nicks = re.findall(r'nickname\s*=\s*"([a-z0-9_]+)"', src)
        cat = os.path.relpath(root, libvips_dir).split(os.sep)[0]
        m = re.search(r'(#if[^\n]*\n)?[^\n]*\n?\s*operation_class->flags \|= VIPS_OPERATION_UNTRUSTED', src)
        flag = "flags |= VIPS_OPERATION_UNTRUSTED" in src
        cond = None
        if flag:
            mm = re.search(r'#if\s+([^\n]+)\n(?:[^\n]*\n){0,2}?\s*operation_class->flags \|= VIPS_OPERATION_UNTRUSTED', src)
            if mm:
                cond = mm.group(1).strip()
        for n in nicks:
            category.setdefault(n, cat)
            if flag:
                untrusted[n] = True
                if cond:
                    cond_untrusted[n] = cond

# --- vips-ffm: parse VImage methods ---
with open(vimage_path, encoding="utf-8") as f:
    lines = f.read().split("\n")

ops = []
i = 0
doc = []
while i < len(lines):
    line = lines[i]
    s = line.strip()
    if s.startswith("///"):
        doc.append(s[3:].lstrip() if s != "///" else "")
        i += 1
        continue
    m = re.match(r'\s*public (static )?([\w<>\.]+) (\w+)\(', line)
    if m and doc:
        # gather signature and body until matching brace close
        sig = line
        j = i
        while "{" not in lines[j]:
            j += 1
            sig += " " + lines[j].strip()
        depth = 0
        body = []
        k = j
        while True:
            depth += lines[k].count("{") - lines[k].count("}")
            body.append(lines[k])
            if depth <= 0 and k > j or (depth == 0 and k == j and "}" in lines[k]):
                break
            k += 1
        bodytxt = "\n".join(body)
        inv = re.search(r'invokeOperation\(arena, "([a-z0-9_]+)"', bodytxt)
        if inv:
            params_str = sig[sig.index("(") + 1: sig.rindex(")")]
            params = []
            for p in [x.strip() for x in params_str.split(",") if x.strip()]:
                p = re.sub(r'\s+', " ", p)
                typ, name = p.rsplit(" ", 1)
                if name in ("args",) or typ == "Arena":
                    continue
                params.append((typ, name))
            pdesc = {}
            opt = []
            summary = []
            in_summary = True
            for d in doc:
                if d.startswith("@param"):
                    in_summary = False
                    parts = d.split(" ", 2)
                    if len(parts) == 3:
                        pdesc[parts[1]] = parts[2]
                elif d.startswith("@optionalArg"):
                    in_summary = False
                    mo = re.match(r'@optionalArg (\S+) \[VipsOption\.(\w+)\](?: \[(\w+)\])? ?(.*)', d)
                    if mo:
                        opt.append(mo.groups())
                elif d.startswith("@"):
                    in_summary = False
                elif in_summary:
                    if d == "" and summary:
                        in_summary = False
                    elif d:
                        summary.append(d)
            ops.append({
                "method": m.group(3),
                "static": bool(m.group(1)),
                "ret": m.group(2),
                "op": inv.group(1),
                "params": params,
                "pdesc": pdesc,
                "opt": opt,
                "summary": " ".join(summary),
            })
        doc = []
        i = k + 1
        continue
    if s and not s.startswith("@"):
        doc = []
    i += 1

CAT_TITLES = {
    "arithmetic": "Arithmetic and statistics",
    "colour": "Colour",
    "conversion": "Conversion (geometry, bands, formats)",
    "convolution": "Convolution (blur, sharpen, edges)",
    "create": "Create (generators, text, matrices)",
    "draw": "Draw (in-place painting)",
    "foreign": "Foreign (load and save)",
    "freqfilt": "Frequency filtering",
    "histogram": "Histogram",
    "iofuncs": "I/O and system",
    "morphology": "Morphology",
    "mosaicing": "Mosaicing",
    "resample": "Resample (resize, thumbnail, transforms)",
}

def esc(t):
    t = t.replace("|", "\\|")
    # turn javadoc links [VImage#foo] / [VipsKernel#X] into monospace
    t = re.sub(r'\[(\w+)#(\w+)\]', r'`\1.\2`', t)
    t = re.sub(r'\[(\w+)\]', r'`\1`', t)
    return t

def jtype(t):
    return t.replace("java.lang.", "")

by_cat = defaultdict(list)
for o in ops:
    by_cat[category.get(o["op"], "other")].append(o)

total = len(ops)
distinct = len({o["op"] for o in ops})
n_untrusted = sum(1 for o in ops if untrusted.get(o["op"]))

out = []
w = out.append
w("// Generated by tools/gen_ops.py from vips-ffm VImage.java and libvips sources. Do not edit by hand.")
w("[appendix]")
w("[[operations-catalogue]]")
w("== Operations catalogue")
w("")
w(f"This catalogue lists *{total}* `VImage` methods that call *{distinct}* libvips operations (vips-ffm 1.11.2, "
  "bindings for libvips 8.19.0). Categories come from the libvips source directory that defines each operation.")
w("")
w("How to read an entry:")
w("")
w("* *Call* is the vips-ffm method. `static` methods create an image (loaders, generators); instance methods take "
  "`this` as the input image `in`.")
w("* *Required* parameters are plain Java arguments. Static methods also take an `Arena` first, not listed here.")
w("* *Optional* parameters are passed as `VipsOption.<Type>(\"name\", value)`. For `Enum` options, the generated enum "
  "class is shown, for example `VipsKernel`.")
w("* icon:warning[] *untrusted* means libvips flags the operation `VIPS_OPERATION_UNTRUSTED`. vips-ffm blocks these "
  "by default (`Vips.allowUntrustedOperations()` unblocks all of them). The flag is read at file level from the libvips "
  "source; a condition is shown when the flag is compiled in only for some library versions.")
w("")
w("[cols=\"3,1,1\",options=\"header\"]")
w(".Operations per category")
w("|===")
w("| Category | Methods | Untrusted")
for cat in sorted(by_cat, key=lambda c: CAT_TITLES.get(c, c)):
    lst = by_cat[cat]
    w(f"| <<ops-{cat},{CAT_TITLES.get(cat, cat)}>> | {len(lst)} | {sum(1 for o in lst if untrusted.get(o['op']))}")
w(f"| *Total* | *{total}* | *{n_untrusted}*")
w("|===")
w("")

for cat in sorted(by_cat, key=lambda c: CAT_TITLES.get(c, c)):
    w(f"[[ops-{cat}]]")
    w(f"=== {CAT_TITLES.get(cat, cat)}")
    w("")
    for o in sorted(by_cat[cat], key=lambda o: o["method"]):
        req = ", ".join(f"{jtype(t)} {n}" for t, n in o["params"])
        call = ("static " if o["static"] else "") + f"{jtype(o['ret'])} {o['method']}({req}{', ' if req else ''}VipsOption...)"
        flag = ""
        if untrusted.get(o["op"]):
            cond = cond_untrusted.get(o["op"])
            flag = " icon:warning[] _untrusted" + (f" when `{cond}`" if cond else "") + "_"
        w(f"[[op-{o['method']}]]")
        w(f"==== `{o['method']}` — libvips `{o['op']}`{flag}")
        w("")
        if o["summary"]:
            w(esc(o["summary"]))
            w("")
        w(f"Call:: `{call}`")
        if o["params"]:
            w("Required::")
            for t, n in o["params"]:
                d = esc(o["pdesc"].get(n, ""))
                w(f"* `{n}` (`{jtype(t)}`){' — ' + d if d else ''}")
        if o["opt"]:
            w("Optional::")
            for name, vtype, enum, d in o["opt"]:
                t = vtype + (f" / `{enum}`" if enum else "")
                w(f"* `{name}` (`{vtype}`{(' / `' + enum + '`') if enum else ''}){' — ' + esc(d) if d else ''}")
        w("")

with open(out_path, "w", encoding="utf-8") as f:
    f.write("\n".join(out) + "\n")

print(f"methods={total} ops={distinct} untrusted_methods={n_untrusted} uncategorised="
      f"{[o['op'] for o in by_cat.get('other', [])]}")
