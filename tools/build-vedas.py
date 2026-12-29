#!/usr/bin/env python3
"""Prepares the Rigveda for the app: one index plus one file per mandala.

The source file is 12.4 MB. Parsed whole on a phone that is a slow, memory-hungry load, so the
app never sees it whole: this writes a small index (the mandalas and their counts) and ten mandala
files, each about the size of the recitation file the app already loads.

Run from the project root:  python3 tools/build-vedas.py [SOURCE.json.gz]
"""
import gzip
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
DEFAULT_SRC = os.path.join(ROOT, 'data', 'rigveda.json.gz')
OUT = os.path.join(ROOT, 'app', 'src', 'main', 'assets', 'vedas')
VEDA = 'rigveda'                 # one folder per Veda
VEDA_OUT = os.path.join(OUT, VEDA)


def clean(text):
    return text if isinstance(text, str) and text.strip() else None


def main(argv):
    src = argv[1] if len(argv) > 1 else DEFAULT_SRC
    opener = gzip.open if src.endswith('.gz') else open
    with opener(src, 'rt', encoding='utf-8') as fh:
        data = json.load(fh)

    os.makedirs(OUT, exist_ok=True)
    for old in os.listdir(OUT):
        if old.endswith('.json'):
            os.remove(os.path.join(OUT, old))

    mandalas = {}
    for sukta in data['suktas']:
        mandalas.setdefault(sukta['mandala'], []).append(sukta)

    index = {
        'vedas': [{
            'id': 'rigveda',
            'name_en': 'Rigveda',
            'name_ml': '\u0d0b\u0d17\u0d4d\u0d35\u0d47\u0d26\u0d02',
            'mandalas': len(mandalas),
            'suktas': sum(len(v) for v in mandalas.values()),
            'verses': sum(s['verse_count'] for v in mandalas.values() for s in v),
        }],
        'mandalas': [],
    }

    for m in sorted(mandalas):
        suktas = []
        verses_total = 0
        for s in sorted(mandalas[m], key=lambda x: x['sukta']):
            verses = []
            for v in s['verses']:
                verses.append({
                    'v': v['v'],
                    'dev': clean(v.get('devanagari')),
                    'latin': clean(v.get('transliteration')),
                    'english': clean(v.get('english')),
                    'malayalam': clean(v.get('malayalam')),
                    'ml_verses': clean(v.get('malayalam_verses')),
                })
            verses_total += len(verses)
            blocks = s.get('english_blocks') or []
            if isinstance(blocks, dict):
                blocks = [b for b in blocks.values() if isinstance(b, str)]
            suktas.append({
                'sukta': s['sukta'],
                'id': s['id'],
                'verse_count': s['verse_count'],
                'rishi': clean(s.get('rishi')),
                'chandas': clean(s.get('chandas')),
                'devata': clean(s.get('devata')),
                'anukramani_ml': clean(s.get('anukramani_ml')),
                'english_blocks': [b for b in blocks if clean(b)] or None,
                'verses': verses,
            })
        path = os.path.join(VEDA_OUT, 'mandala-%d.json' % m)
        with open(path, 'w', encoding='utf-8') as fh:
            json.dump({'mandala': m, 'suktas': suktas}, fh, ensure_ascii=False, separators=(',', ':'))
        index['mandalas'].append({
            'mandala': m,
            'suktas': len(suktas),
            'verses': verses_total,
            'size': os.path.getsize(path),
        })

    os.makedirs(VEDA_OUT, exist_ok=True)
    with open(os.path.join(VEDA_OUT, 'index.json'), 'w', encoding='utf-8') as fh:
        json.dump({'veda': VEDA, 'mandalas': index['mandalas']}, fh, ensure_ascii=False,
                  separators=(',', ':'))
    # the top index is the list of Veda folders the app shows
    top = {'vedas': [{'id': v['id'], 'folder': VEDA, 'name_en': v['name_en'],
                      'name_ml': v['name_ml'], 'mandalas': v['mandalas'],
                      'suktas': v['suktas'], 'verses': v['verses']} for v in index['vedas']]}
    with open(os.path.join(OUT, 'index.json'), 'w', encoding='utf-8') as fh:
        json.dump(top, fh, ensure_ascii=False, separators=(',', ':'))

    total = os.path.getsize(os.path.join(OUT, 'index.json')) + sum(m['size'] for m in index['mandalas'])
    print('index: %d mandalas, %d suktas, %d verses'
          % (len(index['mandalas']), sum(m['suktas'] for m in index['mandalas']),
             sum(m['verses'] for m in index['mandalas'])))
    for m in index['mandalas']:
        print('  mandala %2d: %4d suktas %5d verses %8d bytes' % (m['mandala'], m['suktas'], m['verses'], m['size']))
    print('prepared total: %d bytes (source %d bytes)' % (total, os.path.getsize(src)))
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
