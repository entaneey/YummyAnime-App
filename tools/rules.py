import re
url,css=set(),set()
ok={'third-party','xmlhttprequest','script','subdocument','popup','media','important','image','other'}
for f in ('/tmp/base.txt','/tmp/ru.txt'):
    for l in open(f,encoding='utf-8'):
        l=l.strip()
        if l.startswith('!') or '\t' in l: continue
        m=re.match(r'(@@)?\|\|([a-z0-9.-]+\.[a-z]+)(/[^$\s]+)(?:\$([a-z,-]+))?$',l)
        if m:
            if len(m[3])>2 and (not m[4] or set(m[4].split(','))<=ok): url.add(('a' if m[1] else 'b',m[2],m[3]))
            continue
        m=re.match(r'([a-z0-9.,-]*)##([^+^].*)$',l)
        if m and not re.search(r':(has-text|contains|matches-|xpath|upward|remove|style)|\[-ext-|[{}<]',m[2]):
            if m[1]: css.update((d,m[2]) for d in m[1].split(',') if d)
            elif 'ru.txt' in f: css.add(('*',m[2]))
open('assets/url.txt','w').write('\n'.join('\t'.join(x) for x in sorted(url)))
open('assets/css.txt','w').write('\n'.join('\t'.join(x) for x in sorted(css)))
print(len(url),len(css))
