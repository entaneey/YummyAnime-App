import re
block,allow=set(),set()
for f in ('/tmp/dns.txt','/tmp/ru.txt'):
    for l in open(f,encoding='utf-8'):
        m=re.match(r'(@@)?\|\|([a-z0-9.-]+\.[a-z0-9-]+)\^(\$(?:third-party|popup|important)(?:,(?:third-party|popup|important))*)?$',l.strip())
        if m: (allow if m[1] else block).add(m[2])
safe=('yummyani.me','yani.tv')
out=sorted(d for d in block-allow if not any(d==s or d.endswith('.'+s) for s in safe))
open('assets/block.txt','w').write('\n'.join(out)); print(len(out))
