#!/usr/bin/env python3
"""Merge returned meanings into the app's data files.

Takes one or more JSON files holding meanings keyed by entry and page, and writes
them into sandhya.json (per-page meanings under each text) and parayanam.json
(each page's meaning fields). Refuses to write anything if a record does not
match a known entry or page, so a bad file cannot half-apply.

Usage: merge-meanings.py FILE [FILE ...] [--assets DIR] [--dry-run]
"""
import json, sys, os

def records(doc):
    out = []
    def take(obj):
        if isinstance(obj, dict):
            eid = obj.get('entry_id') or obj.get('id') or obj.get('entry')
            page = obj.get('page')
            if isinstance(page, str) and page.isdigit(): page = int(page)
            if eid and isinstance(page, int):
                out.append((eid, page, obj.get('meaning_en') or obj.get('en') or '',
                            obj.get('meaning_ml') or obj.get('ml') or ''))
                return
            for v in obj.values(): take(v)
        elif isinstance(obj, list):
            for v in obj: take(v)
    take(doc)
    return out

def main(argv):
    assets = '/workspace/JapaMala/app/src/main/assets'
    dry = '--dry-run' in argv
    files = [a for a in argv[1:] if not a.startswith('--')]
    if '--assets' in argv: assets = argv[argv.index('--assets') + 1]
    recs = []
    for f in files:
        with open(f, encoding='utf-8') as fh: recs += records(json.load(fh))
    if not recs: sys.exit('no (entry, page, meaning) records found in the given files')
    sp = os.path.join(assets, 'sandhya.json'); pp = os.path.join(assets, 'parayanam.json')
    sandhya = json.load(open(sp, encoding='utf-8')); para = json.load(open(pp, encoding='utf-8'))
    s_entries = {e['id']: e for e in sandhya['entries']}
    p_entries = {e['id']: e for e in para['entries']}
    by_text, by_para, bad = {}, {}, []
    for eid, page, en, ml in recs:
        if not (en.strip() or ml.strip()): continue
        if eid in s_entries:
            key = s_entries[eid].get('verses_ref') or ''
            if not key or key not in sandhya.get('texts', {}):
                bad.append((eid, page, 'no text for this entry')); continue
            by_text.setdefault(key, {})[page] = [en, ml]
        elif eid in p_entries:
            pages = p_entries[eid]['pages']
            if not (1 <= page <= len(pages)):
                bad.append((eid, page, 'page out of range 1..%d' % len(pages))); continue
            by_para.setdefault(eid, {})[page - 1] = [en, ml]
        else:
            bad.append((eid, page, 'unknown entry'))
    if bad:
        for b in bad[:20]: print('  REJECTED', b)
        sys.exit('%d record(s) do not fit the data; nothing was written' % len(bad))
    print('records with text: %d' % (sum(len(v) for v in by_text.values()) + sum(len(v) for v in by_para.values())))
    for key, pages in by_text.items():
        pm = sandhya['texts'][key].setdefault('page_meanings', {})
        for n, (en, ml) in pages.items(): pm[str(n)] = {'en': en, 'ml': ml}
        print('  sandhya %-24s pages filled %d, English %d, Malayalam %d' % (key, len(pm),
              sum(1 for v in pm.values() if v.get('en','').strip()), sum(1 for v in pm.values() if v.get('ml','').strip())))
    for eid, pages in by_para.items():
        pg = p_entries[eid]['pages']
        for i, (en, ml) in pages.items():
            if en.strip(): pg[i]['meaning_en'] = en
            if ml.strip(): pg[i]['meaning_ml'] = ml
        print('  parayanam %-24s pages %d, English %d, Malayalam %d' % (eid, len(pg),
              sum(1 for q in pg if (q.get('meaning_en') or '').strip()), sum(1 for q in pg if (q.get('meaning_ml') or '').strip())))
    if dry:
        print('dry run: nothing written'); return
    for path, doc in ((sp, sandhya), (pp, para)):
        with open(path, 'w', encoding='utf-8') as fh: json.dump(doc, fh, ensure_ascii=False, indent=1)
        print('wrote', path)

if __name__ == '__main__':
    main(sys.argv)
