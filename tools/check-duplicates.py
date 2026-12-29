#!/usr/bin/env python3
"""No text twice: the duplicate check every build runs before it is packed.

Reads every data file in the assets folder, works out what each section actually lists (the same
rules the app applies), then compares the text of every listed entry with every other, unit by
unit: a mantra's words, a sandhya stanza or step, a recitation page.

- FAIL (exit 1) when the same text, of any length worth comparing, appears in two different
  sections. That is a duplicate the user would meet twice, and the build must not ship.
- The Kerala household sequence is the one documented exception: it is a sequence of steps that
  are other entries' texts, by design. Its shared steps are counted and printed, never failed.
- Duplicates inside one section are printed as notes; they are the section's own business.

Usage: check-duplicates.py [ASSETS_DIR]
"""
import json
import os
import re
import sys
import unicodedata

DANDA = ('\u0964', '\u0965')
MIN_UNIT = 20          # characters, after flattening, before a text is worth comparing
SEQUENCE = 'household_sequence'


def flat(text):
    """Letters and their vowel marks only: punctuation, spacing and danda marks do not count."""
    if not text:
        return ''
    t = unicodedata.normalize('NFC', text)
    for d in DANDA:
        t = t.replace(d, ' ')
    t = re.sub(r'[^\w\u0d00-\u0d7f\u0900-\u097f]+', ' ', t.lower())
    return re.sub(r'\s+', ' ', t).strip()


def units(text):
    """Each paragraph, stanza or page on its own, so one repeated page is caught."""
    out = []
    for chunk in re.split(r'[\n|]+', text or ''):
        f = flat(chunk)
        if len(f) >= MIN_UNIT and f not in out:
            out.append(f)
    whole = flat(text)
    if whole and whole not in out:
        out.append(whole)          # the entry's own text, however short
    return out


def load(assets, name):
    path = os.path.join(assets, name)
    if not os.path.exists(path):
        return None
    with open(path, encoding='utf-8') as fh:
        return json.load(fh)


def sandhya_has_text(entry, texts):
    if entry.get('steps_ref') and texts.get('household_steps'):
        return True
    ref = entry.get('verses_ref') or ''
    if ref and texts.get(ref):
        return True
    return bool((entry.get('first_stanza_malayalam') or '').strip()
                or (entry.get('malayalam') or '').strip()
                or (entry.get('transliteration') or '').strip())


def main(argv):
    assets = argv[1] if len(argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets')
    mantras = load(assets, 'mantras.json')
    sandhya = load(assets, 'sandhya.json')
    parayanam = load(assets, 'parayanam.json')
    vedas = load(assets, 'vedas.json')

    items = []          # (section, id, [units])
    if mantras:
        for e in mantras.get('entries', []):
            u = units(e.get('malayalam') or e.get('devanagari'))
            if u:
                items.append(('Mantras', e.get('id', ''), u))
    para_ids = set()
    if parayanam:
        for e in parayanam.get('entries', []):
            para_ids.add(e.get('id', ''))
            text = '\n'.join(p.get('ml') or '' for p in e.get('pages', []))
            if not flat(text):
                text = '\n'.join(p.get('dev') or '' for p in e.get('pages', []))
            u = units(text)
            if u:
                items.append(('Recitations', e.get('id', ''), u))
    if sandhya:
        texts = sandhya.get('texts', {}) or {}
        mantra_words = {flat(e.get('malayalam')) for e in (mantras or {}).get('entries', []) if flat(e.get('malayalam'))}
        for e in sandhya.get('entries', []):
            if e.get('verification') == 'verified-but-out-of-scope':
                continue
            if not sandhya_has_text(e, texts):
                continue
            if e.get('id') in para_ids:                       # read in Recitations
                continue
            if flat(e.get('malayalam')) in mantra_words:      # read in Mantras
                continue
            parts = [e.get('first_stanza_malayalam'), e.get('malayalam')]
            block = texts.get(e.get('verses_ref') or '') or {}
            for key in ('stanzas', 'blocks', 'verses'):
                for x in block.get(key, []) or []:
                    parts.append(x if isinstance(x, str) else (x.get('ml') or x.get('malayalam') or ''))
            if e.get('steps_ref'):
                for st in (texts.get('household_steps') or {}).get('steps', []) or []:
                    if isinstance(st, dict):
                        parts.append(st.get('malayalam') or st.get('ml') or '')
                    else:
                        parts.append(st)
            u = []
            for p in parts:
                for one in units(p):
                    if one not in u:
                        u.append(one)
            if u:
                items.append(('Nitya Namam', e.get('id', ''), u))
    if vedas:
        for e in vedas.get('entries', []) or vedas.get('suktas', []):
            u = units(e.get('malayalam') or e.get('ml') or '')
            if u:
                items.append(('Vedas', e.get('id', ''), u))
    # each Veda is its own folder of mandala files
    veda_dirs = []
    veda_root = os.path.join(assets, 'vedas')
    if os.path.isdir(veda_root):
        veda_dirs.append(veda_root)
        for name in sorted(os.listdir(veda_root)):
            one = os.path.join(veda_root, name)
            if os.path.isdir(one):
                veda_dirs.append(one)
    for veda_dir in veda_dirs:
        if not os.path.isdir(veda_dir):
            continue
        for name in sorted(os.listdir(veda_dir)):
            if not (name.startswith('mandala-') and name.endswith('.json')):
                continue
            with open(os.path.join(veda_dir, name), encoding='utf-8') as fh:
                mandala = json.load(fh)
                for sukta in mandala.get('suktas', []):
                    for verse in sukta.get('verses', []):
                        u = []
                        dev = flat(verse.get('dev'))
                        if dev:
                            u.append(dev)
                        # Vallathol's stanza covers a range; it is compared on the verse it starts on
                        verses_covered = (verse.get('ml_verses') or '').split('-')[0].strip()
                        if verses_covered.isdigit() and int(verses_covered) == verse.get('v'):
                            ml = flat(verse.get('malayalam'))
                            if ml and ml not in u:
                                u.append(ml)
                        if u:
                            items.append(('Vedas', '%s.%d' % (sukta.get('id', ''), verse.get('v', 0)), u))

    # the Bhagavad Gita is a section of its own: one file per chapter, one entry per verse
    gita_root = os.path.join(assets, 'gita')
    if os.path.isdir(gita_root):
        for name in sorted(os.listdir(gita_root)):
            if not (name.startswith('chapter-') and name.endswith('.json')):
                continue
            with open(os.path.join(gita_root, name), encoding='utf-8') as fh:
                chapter = json.load(fh)
            for verse in chapter.get('verses', []):
                u = units(verse.get('malayalam') or verse.get('dev') or '')
                if u:
                    items.append(('Bhagavad Gita', 'BG %s.%s' % (chapter.get('chapter', 0),
                                                                  verse.get('v', 0)), u))

    counts = {}
    for s, i, u in items:
        counts[s] = counts.get(s, 0) + 1
    print('listed entries: ' + ', '.join('%s %d' % (k, v) for k, v in sorted(counts.items())))

    seen = {}          # unit -> (section, id)
    failures, notes, sequence_shared = [], [], 0
    for section, eid, us in items:
        for u in us:
            first = seen.get(u)
            if first is None:
                seen[u] = (section, eid)
                continue
            fsection, fid = first
            if fsection == section:
                notes.append((section, fid, section, eid, len(u), u[:40]))
            elif SEQUENCE in (fid, eid):
                sequence_shared += 1
            else:
                failures.append((fsection, fid, section, eid, len(u)))

    merged = {}
    for fsection, fid, section, eid, size in failures:
        key = (fsection, fid, section, eid)
        merged[key] = merged.get(key, 0) + 1
    for (fsection, fid, section, eid), count in merged.items():
        print('  DUPLICATE: %s/%s and %s/%s share %d passage(s) of the same text' % (fsection, fid, section, eid, count))
    for n in notes[:8]:
        print('  note, same section: %s/%s and %s/%s share %d characters: %s' % n)
    if len(notes) > 8:
        print('  note: %d more repeats inside one section, not listed' % (len(notes) - 8))
    if sequence_shared:
        print('  note: the household sequence recites %d of these texts as its steps, by design' % sequence_shared)

    if failures:
        print('STOP: %d duplicate passage(s) across sections. This build must not ship.' % len(failures))
        return 1
    print('no text is duplicated across the sections')

    # the recitation ids are held in code as well, so the Nitya Namam list can leave those entries
    # out before any tab is opened. The two must never drift apart.
    if parayanam:
        data_ids = sorted(str(e.get('id', '')) for e in parayanam.get('entries', []))
        code = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main',
                            'java', 'com', 'accesstechhub', 'japadeepam', 'ParayanamStore.java')
        try:
            source = open(code, encoding='utf-8').read()
        except OSError:
            source = ''
        block = re.search(r'IDS\s*=[\s\S]*?\)\)\);', source)
        code_ids = sorted(re.findall(r'"([a-z_]+)"', block.group(0))) if block else []
        if code_ids != data_ids:
            print('STOP: the recitation ids in ParayanamStore.java and parayanam.json disagree.')
            print('  in the code: %s' % ', '.join(code_ids))
            print('  in the data: %s' % ', '.join(data_ids))
            return 1
        print('the recitation ids in the code match the data: %s' % ', '.join(code_ids))
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
