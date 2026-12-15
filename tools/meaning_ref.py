#!/usr/bin/env python3
"""Reference implementation of potion-base-8M embedding (model2vec, MIT) with a plain BERT WordPiece tokenizer,
the exact algorithm ported to Kotlin in core/Meaning.kt. Verified against model2vec's own encode()."""
import json, unicodedata, numpy as np
def load(d='/tmp/potion'):
    from safetensors.numpy import load_file
    t = json.load(open(f'{d}/tokenizer.json')); vocab = t['model']['vocab']
    E = list(load_file(f'{d}/model.safetensors').values())[0]
    return vocab, E
def is_punct(ch):
    cp = ord(ch)
    if (33 <= cp <= 47) or (58 <= cp <= 64) or (91 <= cp <= 96) or (123 <= cp <= 126): return True
    return unicodedata.category(ch).startswith('P')
def normalize(text):
    out = []
    for ch in text:
        cp = ord(ch)
        if cp == 0 or cp == 0xFFFD or (unicodedata.category(ch).startswith('C') and ch not in '\t\n\r'): continue
        if ch in '\t\n\r' or unicodedata.category(ch) == 'Zs': out.append(' '); continue
        if 0x4E00 <= cp <= 0x9FFF: out.append(f' {ch} '); continue
        out.append(ch)
    s = ''.join(out).lower()
    s = ''.join(c for c in unicodedata.normalize('NFD', s) if unicodedata.category(c) != 'Mn')
    return s
def pretokenize(s):
    words = []
    for w in s.split():
        cur = ''
        for ch in w:
            if is_punct(ch):
                if cur: words.append(cur); cur = ''
                words.append(ch)
            else: cur += ch
        if cur: words.append(cur)
    return words
def wordpiece(word, vocab, unk='[UNK]'):
    if len(word) > 100: return [vocab[unk]]
    ids, start = [], 0
    while start < len(word):
        end, cur = len(word), None
        while start < end:
            sub = word[start:end] if start == 0 else '##' + word[start:end]
            if sub in vocab: cur = vocab[sub]; break
            end -= 1
        if cur is None: return [vocab[unk]]
        ids.append(cur); start = end
    return ids
def tokenize(text, vocab):
    return [i for w in pretokenize(normalize(text)) for i in wordpiece(w, vocab)]
def embed(text, vocab, E, drop_unk=True):
    ids = tokenize(text, vocab)
    if drop_unk: ids = [i for i in ids if i != vocab['[UNK]']]
    if not ids: return np.zeros(E.shape[1], np.float32)
    v = E[ids].mean(0); n = np.linalg.norm(v); return v / n if n > 0 else v
if __name__ == '__main__':
    from model2vec import StaticModel
    m = StaticModel.from_pretrained('/tmp/potion'); vocab, E = load()
    tests = ['protection against enemies', 'Banishing ritual of the Pentagram', 'Talisman of Venus for love, drawn in the hour of Venus.',
             "Hekate's supper at the crossroads (Deipnon)", 'Raphaël, Tzaphqiel; Agla & Tetragrammaton — vibrate 7 times!', 'xqzzv unknownword', 'אגלא Ἑκάτη']
    for unkmode in (True, False):
        sims = [float(np.dot(embed(t, vocab, E, unkmode), m.encode([t])[0])) for t in tests]
        print('drop_unk' if unkmode else 'keep_unk', [round(x, 4) for x in sims])
