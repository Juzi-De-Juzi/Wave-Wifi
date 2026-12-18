import sys
P='app/src/main/java/com/jzh/gunmu/T.java'
src=open(P,encoding='utf-8').read()
prefix=src[:src.index('    private static final String[] ZH = {')]
suffix=src[src.index('    private static final HashMap<String, String> CACHE'):]
rows=[]
for f in sys.argv[1:]:
    for line in open(f,encoding='utf-8').read().splitlines():
        if not line: continue
        cells=line.split('\t')
        if len(cells)!=8:
            print('BAD',len(cells),line[:60]); continue
        rows.append(cells)
seen=set(); out=[]
for c in rows:
    if c[0] in seen: continue
    seen.add(c[0]); out.append(c)
def esc(s): return s.replace('\\','\\\\').replace('"','\\"')
names=['ZH','TW','EN','JA','KO','FR','RU','ES']
buf=[prefix]
for k,n in enumerate(names):
    buf.append('    private static final String[] %s = {\n' % n)
    buf.append('\n'.join('        "%s",' % esc(r[k]) for r in out))
    buf.append('\n    };\n\n')
buf.append(suffix)
open(P,'w',encoding='utf-8').write(''.join(buf))
print('entries',len(out))
