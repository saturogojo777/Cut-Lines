import os, glob, re, subprocess, hashlib
def unique_colors(path):
    try:
        from PIL import Image
        im = Image.open(path)
        im.load()
        w, h = im.size
        if w > 270:
            im = im.resize((270, max(1, int(h * 270 / w))))
        colors = im.getcolors(maxcolors=10000000)
        return (str(len(colors)) if colors else '>max', im.mode)
    except Exception:
        pass
    try:
        out = subprocess.run(['identify', '-format', '%k', path], capture_output=True, text=True, timeout=20)
        if out.returncode == 0 and out.stdout.strip().isdigit():
            return (out.stdout.strip(), 'imagemagick')
    except Exception:
        pass
    return ('-', 'size-heuristic')
lines = []
for path in sorted(glob.glob('shot-*.png')):
    slug = path[5:-4]
    size = os.path.getsize(path)
    md5 = hashlib.md5(open(path, 'rb').read()).hexdigest()
    uniq, mode = unique_colors(path)
    nodes = 0
    texts = 0
    ui = 'ui-%s.xml' % slug
    if os.path.exists(ui):
        xml = open(ui, errors='ignore').read()
        nodes = xml.count('<node ')
        texts = len([t for t in re.findall(r'text="([^"]*)"', xml) if t.strip()])
    if uniq.isdigit() and int(uniq) < 8:
        verdict = 'BLANK-SUSPECT'
    elif size < 12000 and texts < 3:
        verdict = 'BLANK-SUSPECT'
    else:
        verdict = 'OK'
    lines.append('%s | size=%d | md5=%s | unique_colors=%s (%s) | nodes=%d texts=%d | verdict=%s' % (path, size, md5[:8], uniq, mode, nodes, texts, verdict))
open('png-analysis.txt', 'w').write('\n'.join(lines) + ('\n' if lines else ''))
print('\n'.join(lines))
