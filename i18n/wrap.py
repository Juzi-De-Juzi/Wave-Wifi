import re, sys, os
CJK = re.compile(r'[\u4e00-\u9fff]')
def parts(raw): return raw.split('\\n')
def ws(seg):
    lead = seg[:len(seg) - len(seg.lstrip(' '))]
    trail = seg[len(seg.rstrip(' ')):]
    return lead, seg.strip(' '), trail
def expr(raw):
    out = []
    for p in parts(raw):
        l, c, t = ws(p)
        piece = ('T.of("%s")' % c) if CJK.search(c) else (('"%s"' % c) if c else '')
        if l: piece = '"%s" + ' % l + piece
        if t and piece: piece = piece + ' + "%s"' % t
        if piece: out.append(piece)
    return ' + "\\n" + '.join(out)
def transform(path):
    src = open(path, encoding='utf-8').read()
    out, i, n, cores = [], 0, 0, []
    while i < len(src):
        ch = src[i]
        if ch == '"':
            j = i + 1
            while j < len(src):
                if src[j] == '\\': j += 2; continue
                if src[j] == '"': break
                j += 1
            raw = src[i+1:j]
            if CJK.search(raw) and src[max(0,i-7):i] != 'T.of("':
                out.append(expr(raw)); n += 1
                for p in parts(raw):
                    _, c, _ = ws(p)
                    if CJK.search(c): cores.append(c)
            else:
                out.append(src[i:j+1])
            i = j + 1
            continue
        out.append(ch); i += 1
    open(path, 'w', encoding='utf-8').write(''.join(out))
    return n, cores
if __name__ == '__main__':
    allc = []
    for p in sys.argv[1:]:
        c, cores = transform(p)
        allc += cores
        print(p, c, 'wrapped')
    d = os.path.dirname(os.path.abspath(sys.argv[1]))
    uniq = sorted(set(allc))
    open(os.path.join(d, 'new_zh.txt'), 'w', encoding='utf-8').write('\n'.join(uniq))
    print('cores', len(uniq))
