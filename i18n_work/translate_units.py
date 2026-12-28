import json, sys, time, urllib.parse, urllib.request, os

lang = sys.argv[1]
units = json.load(open('i18n_work/units.json', encoding='utf-8'))
SEP = '|||'
MAX_CHARS = 380

def make_batches():
    cur, size = [], 0
    for i, u in enumerate(units):
        extra = len(u) + (len(SEP) if cur else 0)
        if cur and size + extra > MAX_CHARS:
            yield cur
            cur, size = [], 0
            extra = len(u)
        cur.append(i)
        size += extra
    if cur:
        yield cur

def translate(q):
    params = {'q': q, 'langpair': 'zh-CN|' + lang, 'de': 'lyrictag.project@users.noreply.github.com'}
    url = 'https://api.mymemory.translated.net/get?' + urllib.parse.urlencode(params)
    for attempt in range(6):
        try:
            with urllib.request.urlopen(url, timeout=40) as resp:
                data = json.loads(resp.read().decode('utf-8'))
            text = (data.get('responseData') or {}).get('translatedText') or ''
            if data.get('quotaFinished'):
                print('quota finished', flush=True)
            elif text and not text.startswith('MYMEMORY WARNING'):
                return text
            else:
                print('bad response', text[:120], flush=True)
        except Exception as exc:
            print('request failed', attempt, exc, flush=True)
        time.sleep(3 + attempt * 3)
    return None

out = {}
for bi in make_batches():
    q = SEP.join(units[i] for i in bi)
    text = translate(q)
    if text is None:
        print('batch failed', bi[0], flush=True)
        continue
    parts = text.split(SEP)
    if len(parts) != len(bi):
        print('split mismatch', len(bi), len(parts), flush=True)
        for i in bi:
            single = translate(units[i])
            if single:
                out[str(i)] = single.strip()
            time.sleep(0.4)
    else:
        for i, p in zip(bi, parts):
            out[str(i)] = p.strip()
    print('done', bi[0], '-', bi[-1], 'cached', len(out), flush=True)
    time.sleep(0.5)

json.dump(out, open('i18n_work/out_' + lang + '.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('finished', lang, len(out), 'of', len(units), flush=True)
