#!/usr/bin/env python3
"""
Python emulation of Private Librarian pure-Kotlin logic.
Validates VectorMath, TextChunker, FileUtils, Gemma4PromptBuilder, EmbeddingEntity codec.

Run: python3 scripts/detailed_test_emulation.py
Exits 0 on all PASS, 1 on any FAIL.
"""
import hashlib, math, re, struct, sys, os, tempfile, pathlib

PASS = 0
FAIL = 0
def check(name, condition, detail=""):
    global PASS, FAIL
    if condition:
        print(f"  ✅ PASS {name} {detail}")
        PASS += 1
        return True
    else:
        print(f"  ❌ FAIL {name} {detail}")
        FAIL += 1
        return False

# ---------- VectorMath ----------
print("== VectorMath ==")
def cosine_similarity(a,b):
    n = min(len(a), len(b))
    if n==0: return 0.0
    dot = sum(a[i]*b[i] for i in range(n))
    normA = math.sqrt(sum(x*x for x in a[:n]))
    normB = math.sqrt(sum(x*x for x in b[:n]))
    if normA==0 or normB==0: return 0.0
    return dot/(normA*normB)

def l2_normalize(v):
    s = math.sqrt(sum(x*x for x in v))
    if s==0: return v[:]
    return [x/s for x in v]

def hash_embed(text, dimensions=384):
    vector = [0.0]*dimensions
    if not text.strip(): return vector
    tokens = [t for t in re.split(r"[^\w]+", text.lower()) if t]
    if not tokens:
        norm = text.lower()
        for i in range(len(norm)):
            tri = norm[i:i+3]
            bucket = (hash(tri) & 0x7fffffff) % dimensions
            # use python hash is not stable; emulate Kotlin hashCode: use Java-like
            # For test we use deterministic simple approach: just check properties, not exact buckets
            # So we skip exact comparison and use our own bucket method
            vector[bucket] += 1
    else:
        # emulate Kotlin: use Python's hash with java hashCode emulation
        def java_hash(s):
            h=0
            for ch in s:
                h = (31*h + ord(ch)) & 0xFFFFFFFF
                if h & 0x80000000: h = -((~h+1) & 0xFFFFFFFF)
            return h
        for token in tokens:
            h1 = java_hash(token)
            h2 = java_hash(token[::-1])
            i1 = (h1 & 0x7fffffff) % dimensions
            i2 = (h2 & 0x7fffffff) % dimensions
            vector[i1]+=1
            vector[i2]+=0.5
            if len(token)>3:
                pref = token[:3]
                i3 = (java_hash(pref) & 0x7fffffff) % dimensions
                vector[i3]+=0.25
    # l2 normalize
    s = math.sqrt(sum(x*x for x in vector))
    if s==0: return vector
    return [x/s for x in vector]

check("cos identical 1", abs(cosine_similarity([1,2,3],[1,2,3])-1.0)<1e-5)
check("cos orthogonal 0", abs(cosine_similarity([1,0],[0,1]))<1e-5)
check("cos opposite -1", abs(cosine_similarity([1,0],[-1,0])+1.0)<1e-5)
check("cos zero vector 0", cosine_similarity([0,0],[1,0])==0.0)
check("l2 norm [3,4] ->5", all(abs(a-b)<1e-5 for a,b in zip(l2_normalize([3,4]), [0.6,0.8])))
v = hash_embed("private librarian privacy", 64)
check("hashEmbed deterministic", hash_embed("private librarian privacy",64)==hash_embed("private librarian privacy",64))
norm = math.sqrt(sum(x*x for x in v))
check("hashEmbed L2 ~1", abs(norm-1.0)<1e-4, f"norm={norm}")
check("hashEmbed blank zero", all(x==0 for x in hash_embed("   ", 16)))
# semantic ranking: we can only check that same bucket method gives higher for related
q = hash_embed("battery aware background indexing")
related = hash_embed("WorkManager battery-aware background indexing of documents")
unrelated = hash_embed("chocolate cake recipe with frosting")
s1 = cosine_similarity(q, related)
s2 = cosine_similarity(q, unrelated)
check("semantic ranking related > unrelated", s1 > s2, f"s1={s1:.3f} s2={s2:.3f}")
check("dimensions respected 64", len(hash_embed("hello",64))==64)
check("dimensions respected 384", len(hash_embed("hello",384))==384)

# ---------- TextChunker ----------
print("\n== TextChunker ==")
class TextChunker:
    DEFAULT_CHUNK_SIZE=800
    DEFAULT_OVERLAP=100
    def __init__(self, chunkSize=800, overlap=100):
        assert chunkSize>0 and overlap>=0 and overlap<chunkSize
        self.chunkSize=chunkSize
        self.overlap=overlap
    def chunk(self, text):
        normalized = text.replace("\r\n","\n").replace("\r","\n").strip()
        if not normalized: return []
        if len(normalized) <= self.chunkSize:
            return [{"content":normalized,"index":0,"startOffset":0,"endOffset":len(normalized)}]
        chunks=[]
        start=0
        index=0
        while start < len(normalized):
            end = min(start+self.chunkSize, len(normalized))
            if end < len(normalized):
                window = normalized[start:end]
                br = self.find_break(window)
                if br > self.chunkSize/3:
                    end = start+br
            content = normalized[start:end].strip()
            if content:
                chunks.append({"content":content,"index":index,"startOffset":start,"endOffset":end})
                index+=1
            if end >= len(normalized): break
            start = max(end - self.overlap, start+1)
        return chunks
    def find_break(self, window):
        para = window.rfind("\n\n")
        if para>=0: return para+2
        nl = window.rfind("\n")
        if nl>=0: return nl+1
        for ch in ['.','!','?']:
            idx = window.rfind(ch)
            if idx>=0 and idx+1 < len(window): return idx+1
        sp = window.rfind(" ")
        if sp>=0: return sp+1
        return len(window)

check("empty -> []", TextChunker().chunk("")==[] )
check("blank -> []", TextChunker().chunk("   ")==[] )
c = TextChunker(chunkSize=100, overlap=10).chunk("Hello world")
check("short single chunk", len(c)==1 and c[0]["content"]=="Hello world" and c[0]["index"]==0)
text = " ".join(f"word{i}" for i in range(1,41))
chunks = TextChunker(chunkSize=40, overlap=10).chunk(text)
check("long split >1", len(chunks)>1)
check("each <=40", all(len(ch["content"])<=40 for ch in chunks))
check("start<end", all(ch["startOffset"]<ch["endOffset"] for ch in chunks))
check("index sequential", all(ch["index"]==i for i,ch in enumerate(chunks)))
# paragraph preference
p1="A"*30; p2="B"*30
chunks2 = TextChunker(chunkSize=50, overlap=5).chunk(f"{p1}\n\n{p2}")
check("paragraph prefers A", "A" in chunks2[0]["content"])
# overlap invariant
chunks3 = TextChunker(chunkSize=40, overlap=10).chunk(text)
# check that next start == prev end - overlap (or +1 edge)
ok=True
for a,b in zip(chunks3, chunks3[1:]):
    expected = a["endOffset"] - 10
    if not (b["startOffset"]==expected or b["startOffset"]==a["startOffset"]+1):
        ok=False
check("overlap invariant", ok)

# ---------- FileUtils ----------
print("\n== FileUtils ==")
def document_id_for(path):
    h = hashlib.sha256(path.encode("utf-8")).hexdigest()
    return h[:32]
def snippet_id_for(docId, idx): return f"{docId}_{idx}"
def format_bytes(b):
    if b<1024: return f"{b} B"
    kb=b/1024
    if kb<1024: return f"{kb:.1f} KB"
    mb=kb/1024
    if mb<1024: return f"{mb:.1f} MB"
    gb=mb/1024
    return f"{gb:.2f} GB"

check("documentId stable", document_id_for("/data/notes/a.md")==document_id_for("/data/notes/a.md"))
check("documentId different", document_id_for("/data/notes/a.md")!=document_id_for("/data/notes/b.md"))
check("documentId length 32", len(document_id_for("/data/notes/a.md"))==32)
check("snippetId", snippet_id_for("abc",3)=="abc_3")
check("format 500 B", format_bytes(500)=="500 B")
check("format 2048 KB", "KB" in format_bytes(2048))
check("format 5MiB MB", "MB" in format_bytes(5*1024*1024))
check("format GiB", "GB" in format_bytes(2*1024*1024*1024))

# isIndexable simulation with temp files
with tempfile.TemporaryDirectory() as tmp:
    md_path = pathlib.Path(tmp)/"note.md"
    md_path.write_text("hello", encoding="utf-8")
    bin_path = pathlib.Path(tmp)/"image.bin"
    bin_path.write_bytes(b"\x01\x02\x03")
    empty_path = pathlib.Path(tmp)/"empty.txt"
    empty_path.write_text("", encoding="utf-8")
    # emulate: isFile && canRead && length>0 && ext in set
    def is_indexable(p):
        if not p.is_file(): return False
        if p.stat().st_size<=0: return False
        ext = p.suffix.lstrip(".").lower()
        return ext in {"pdf","md","markdown","txt","text","log","csv","note"}
    check("isIndexable md true", is_indexable(md_path)==True)
    check("isIndexable bin false", is_indexable(bin_path)==False)
    check("isIndexable empty false", is_indexable(empty_path)==False)

# ---------- Gemma4PromptBuilder ----------
print("\n== Gemma4PromptBuilder ==")
DEFAULT_PREAMBLE = "You are a helpful Private Librarian. Answer the question based ONLY on the provided context. If the context is insufficient, say so clearly. Cite relevant passage numbers when helpful."
def build_prompt(query, context, preamble=DEFAULT_PREAMBLE, max_snippet=600):
    safe = query.strip() or "Summarize the available context."
    if not context:
        ctxt = "- No specific context found. Say that you could not find relevant local documents."
    else:
        parts=[]
        for i,item in enumerate(context):
            cleaned = re.sub(r"\s+", " ", item.strip())
            trunc = cleaned[:max_snippet]+"…" if len(cleaned)>max_snippet else cleaned
            parts.append(f"{i+1}. {trunc}")
        ctxt = "\n".join(parts)
    # buildString
    lines=[]
    lines.append("<start_of_turn>user")
    lines.append(preamble)
    lines.append("")
    lines.append("Context:")
    lines.append(ctxt)
    lines.append("")
    lines.append(f"Question: {safe}")
    lines.append("<end_of_turn>")
    lines.append("<start_of_turn>model")
    return "\n".join(lines)

def fallback_answer(query, context):
    if not context:
        return f"I could not find relevant passages in your local library for “{query}”. Try indexing more documents or rephrasing the question."
    bullets = "\n\n".join(f"• {c.strip()}" for c in context[:3])
    return f"Based on your local documents:\n\n{bullets}\n\n_(On-device Gemma model not loaded — showing retrieved excerpts. Place Gemma 4 weights in assets to enable full answers.)_"

p = build_prompt("What is the capital of France?", ["Paris is the capital of France.", "France is in Europe."])
check("prompt markers user", "<start_of_turn>user" in p)
check("prompt markers end", "<end_of_turn>" in p)
check("prompt markers model", "<start_of_turn>model" in p)
check("prompt question", "Question: What is the capital of France?" in p)
check("prompt context1", "Paris is the capital" in p)
check("prompt context2", "France is in Europe." in p)
check("prompt preamble", "Private Librarian" in p)
p2 = build_prompt("Hello", [])
check("prompt empty context", "No specific context found" in p2)
p3 = build_prompt("   ", ["ctx"])
check("prompt blank query fallback", "Summarize the available context." in p3)
# truncation
long_ctx = "A"*700
p4 = build_prompt("Q", [long_ctx])
check("prompt truncation …", "…" in p4 and len(p4)<2000)

fa = fallback_answer("battery", ["WorkManager keeps indexing polite."])
check("fallback contains context", "WorkManager" in fa)
check("fallback gemma notice", "Gemma" in fa)
fa2 = fallback_answer("missing", [])
check("fallback empty could not find", "could not find" in fa2)

# ---------- EmbeddingEntity codec ----------
print("\n== EmbeddingEntity codec ==")
def encode_floats(arr):
    # little-endian
    return b''.join(struct.pack('<f', x) for x in arr)
def decode_floats(blob):
    n = len(blob)//4
    return list(struct.unpack('<'+'f'*n, blob))

orig = [0.1, -0.25, 0.5, 1.0, 0.0]
blob = encode_floats(orig)
restored = decode_floats(blob)
check("blob roundtrip length", len(restored)==len(orig))
check("blob roundtrip values", all(abs(a-b)<1e-6 for a,b in zip(orig, restored)))

# ---------- SearchRepository validation ----------
print("\n== SearchRepository validation ==")
MAX_QUERY_LENGTH=1000
def validate_query(q):
    t=q.strip()
    if not t: return "Please enter a question."
    if len(t)>MAX_QUERY_LENGTH: return f"Question is too long (max {MAX_QUERY_LENGTH} characters)."
    return None
check("empty query error", validate_query("   ") is not None)
check("long query error", validate_query("a"*1001) is not None and "too long" in validate_query("a"*1001))
check("good query ok", validate_query("hello") is None)

# ---------- Summary ----------
print(f"\n=== SUMMARY: {PASS} PASS, {FAIL} FAIL ===")
sys.exit(1 if FAIL else 0)
