#!/usr/bin/env python3
"""Hermetic Prompt Compiler (HPC) v0.1 — turns a project/feature idea spec into a traceable build package.

Pipeline stages follow the owner's "Prompt Engineering OS" (OmniPrompt Architect), Master Execution Pipeline,
pp. 9-20: 1 intent resolution, 2 task classification, 3 context engineering, 4 prompt architecture, 5 capability
expansion, 6 robustness and security, 7 evaluation design, 8 recursive optimisation (here: deterministic lint/critique).
The intermediate representation follows the V7 spec "ConfluenceSpecIR" (requirements traced to tasks, tests and artifacts).

Two render modes: "conventional" (plain engineering prompt) and "hermetic" (the same content organised by a
Tree-of-Life / ceremonial-phase metaphor). The metaphor is an organising device chosen by the user; the compiler
makes no claim that it improves model performance. `compare` reports structural coverage only.

Usage:
  python3 hpc.py compile <spec.json> <out_dir> [--mode conventional|hermetic|both]
  python3 hpc.py lint <out_dir>/ir.json
  python3 hpc.py status <out_dir>/ir.json <req_id>=<built|blocked|deferred> ...
"""
import json, sys, os, re, hashlib, datetime

SOURCE = "Prompt Engineering OS (owner's PDF), Master Execution Pipeline, pp. 9-20"
PHASES = ["intent", "classification", "context", "architecture", "capability", "robustness", "evaluation", "optimisation"]
CATEGORIES = {  # phase 2 categories (p. 10) with keyword triggers
    "coding": r"\b(code|app|android|kotlin|screen|build|api|function|module)\b", "extraction": r"\b(extract|parse|mine|import)\b",
    "research": r"\b(research|source|book|citation|provenance)\b", "schema-constrained generation": r"\b(schema|json|table|typed)\b",
    "agent workflow": r"\b(agent|workflow|pipeline|automat)\b", "multimodal interpretation": r"\b(image|picture|art|visual|photo)\b",
    "evaluation / benchmarking": r"\b(test|validate|verify|benchmark|evaluate)\b", "planning": r"\b(plan|roadmap|sprint|schedule)\b"}
ROBUSTNESS = [  # phase 6 checklist (p. 17)
    ("ambiguity", r"\b(assum|clarif|ambigu)"), ("hallucination / unsupported certainty", r"\b(source|cite|page|provenance|verify)"),
    ("prompt injection / malicious input", r"\b(untrusted|sanitize|sanitise|validate input|injection|hostile)"),
    ("schema violation", r"\b(schema|validat)"), ("uncontrolled file/system mutation", r"\b(sandbox|permission|rollback|backup|private storage|no overwrite)"),
    ("conflicting constraints", r"\b(priority|conflict|trade-?off)"), ("long-context drift", r"\b(handoff|state file|checkpoint|session)")]
SEPHIROTH = [  # hermetic render: each IR section placed on the Tree (organising metaphor only)
    ("Kether", "crown / single intent", "intent"), ("Chokmah", "first impulse / strategy", "classification"), ("Binah", "form / context and structure", "context"),
    ("Chesed", "expansion / capabilities", "capability"), ("Geburah", "severity / constraints, security, rollback", "robustness"),
    ("Tiphareth", "harmony / integrated architecture", "architecture"), ("Netzach", "beauty / user experience", "ux"), ("Hod", "logic / evaluation and tests", "evaluation"),
    ("Yesod", "foundation / state, memory, data", "state"), ("Malkuth", "kingdom / tasks, files, release", "tasks")]
CEREMONY = [("Banishing", "clear the workspace: inventory current state, back up, define rollback"), ("Circle", "set boundaries: permissions, sandbox, private data, licences"),
            ("Invocation", "activate dependencies and sources in order"), ("Operation", "implement tasks in dependency order"),
            ("Consecration", "validate: tests, schema checks, signed release receipt"), ("License to depart / Closing", "record state, handoff, clean up temporary files")]

def rid(prefix, i): return f"{prefix}-{i:03d}"
def h(s): return hashlib.sha256(s.encode()).hexdigest()[:12]

def compile_ir(spec):
    """Phases 1-7: build the ConfluenceSpecIR from a spec dict."""
    text = " ".join([spec.get("idea", "")] + spec.get("constraints", []) + spec.get("assumptions", []) + spec.get("failure_modes", []) + spec.get("permissions", [])
                    + [r["text"] for r in spec.get("requirements", [])] + [a for r in spec.get("requirements", []) for a in r.get("acceptance", [])]).lower()
    reqs = []
    for i, r in enumerate(spec.get("requirements", []), 1):
        reqs.append({"id": rid("REQ", i), "text": r["text"], "priority": r.get("priority", "must"), "acceptance": r.get("acceptance", []),
                     "status": r.get("status", "planned"), "source_requirement": r.get("source")})
    tasks, tests = [], []
    for r in reqs:
        for j, a in enumerate(r["acceptance"] or ["(missing acceptance criterion)"], 1):
            tests.append({"id": f"TEST-{r['id'][4:]}-{j}", "requirement": r["id"], "check": a, "kind": "unit" if re.search(r"\b(compute|parse|map|match|count|valid)", a.lower()) else "manual"})
    for i, t in enumerate(spec.get("tasks", []), 1):
        tasks.append({"id": rid("TASK", i), "text": t["text"], "requirements": t.get("requirements", []), "after": t.get("after", []), "artifacts": t.get("artifacts", [])})
    ir = {
        "ir": "ConfluenceSpecIR", "version": "0.1", "compiled": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"), "pipeline_source": SOURCE,
        "product": spec.get("product"), "platform": spec.get("platform"), "feature": spec.get("feature"),
        "intent": {"explicit_goal": spec.get("idea"), "implicit_goal": spec.get("implicit_goal"), "assumptions": spec.get("assumptions", []),
                   "output_form": spec.get("output_form"), "success_criteria": spec.get("success_criteria", []), "failure_modes": spec.get("failure_modes", [])},
        "classification": [c for c, pat in CATEGORIES.items() if re.search(pat, text)],
        "context": {"stable_rules": spec.get("constraints", []), "sources": spec.get("sources", []), "state": spec.get("state", []), "inputs": spec.get("inputs", [])},
        "user_stories": spec.get("user_stories", []), "domain_entities": spec.get("entities", []), "permissions": spec.get("permissions", []),
        "license_constraints": spec.get("licences", []), "ux": spec.get("ux", []),
        "requirements": reqs, "implementation_tasks": tasks, "acceptance_tests": tests,
        "robustness": [{"risk": k, "addressed": bool(re.search(p, text))} for k, p in ROBUSTNESS],
        "uncertainty": spec.get("uncertainty", []),
    }
    ir["lint"] = lint(ir)
    return ir

def topo(tasks):
    ids = {t["id"] for t in tasks}; order, seen, temp = [], set(), set()
    deps = {t["id"]: [d for d in t["after"] if d in ids] for t in tasks}
    def visit(n):
        if n in seen: return
        if n in temp: raise ValueError(f"cycle at {n}")
        temp.add(n); [visit(d) for d in deps[n]]; temp.discard(n); seen.add(n); order.append(n)
    for t in tasks: visit(t["id"])
    return order

def lint(ir):
    """Phase 8 as deterministic critique: every requirement traced, DAG acyclic, risks covered."""
    issues = []
    rids = {r["id"] for r in ir["requirements"]}
    for r in ir["requirements"]:
        if not r["acceptance"]: issues.append(f"{r['id']}: no acceptance criterion")
        if not any(r["id"] in t["requirements"] for t in ir["implementation_tasks"]) and r["status"] not in ("blocked", "deferred"):
            issues.append(f"{r['id']}: no task implements it and it is not marked blocked/deferred")
    for t in ir["implementation_tasks"]:
        bad = [x for x in t["requirements"] if x not in rids]
        if bad: issues.append(f"{t['id']}: traces to unknown requirement {bad}")
        if not t["requirements"]: issues.append(f"{t['id']}: traces to no requirement")
        bad = [x for x in t["after"] if x not in {u['id'] for u in ir['implementation_tasks']}]
        if bad: issues.append(f"{t['id']}: depends on unknown task {bad}")
    try: topo(ir["implementation_tasks"])
    except ValueError as e: issues.append(str(e))
    for r in ir["robustness"]:
        if not r["addressed"]: issues.append(f"robustness: '{r['risk']}' not addressed in idea/constraints/requirements")
    return {"ok": not any(not i.startswith("robustness") for i in issues), "issues": issues}

def render(ir, mode):
    L = []
    if mode == "conventional":
        L += [f"# Build brief: {ir['feature']} ({ir['product']}, {ir['platform']})", "", "## Goal", ir["intent"]["explicit_goal"] or "", ""]
        sections = [("Constraints", ir["context"]["stable_rules"]), ("Sources", ir["context"]["sources"]), ("Assumptions", ir["intent"]["assumptions"]),
                    ("User stories", ir["user_stories"]), ("Permissions", ir["permissions"]), ("Licences", ir["license_constraints"]), ("UX", ir["ux"])]
        for name, items in sections:
            if items: L += [f"## {name}"] + [f"- {x}" for x in items] + [""]
        L += ["## Requirements"] + [f"- **{r['id']}** ({r['priority']}): {r['text']}" for r in ir["requirements"]] + [""]
        extra = [r["text"] for r in ir["requirements"] if r["priority"] != "must"]
        L += ["## Capabilities beyond the core (should / could)"] + ([f"- {x}" for x in extra] or ["- none requested; propose only additions that raise quality, as separate requirements"]) + [""]
        L += ["## Tasks (dependency order)"]
        by = {t["id"]: t for t in ir["implementation_tasks"]}
        L += [f"{i}. {by[k]['text']}  ← {', '.join(by[k]['requirements'])}" for i, k in enumerate(topo(ir["implementation_tasks"]), 1)] + [""]
        L += ["## Acceptance tests"] + [f"- {t['id']} [{t['kind']}] {t['check']}" for t in ir["acceptance_tests"]] + [""]
        L += ["## Output", "Return changed files, test results and a release receipt; mark any requirement not built as blocked or deferred with the reason."]
    else:
        L += [f"# Operation: {ir['feature']} ({ir['product']})", "", "_Organising metaphor only: the Tree of Life and the ceremonial phases arrange the same engineering content; no performance claim is made._", ""]
        place = {"intent": [ir["intent"]["explicit_goal"]] + ir["intent"]["success_criteria"], "classification": ir["classification"],
                 "context": ir["context"]["stable_rules"] + ir["context"]["sources"], "capability": [r["text"] for r in ir["requirements"] if r["priority"] != "must"],
                 "robustness": [r["risk"] + (" ✓" if r["addressed"] else " — open") for r in ir["robustness"]] + ir["permissions"],
                 "architecture": [r["text"] for r in ir["requirements"] if r["priority"] == "must"], "ux": ir["ux"],
                 "evaluation": [t["check"] for t in ir["acceptance_tests"]], "state": ir["context"]["state"] + ir["domain_entities"],
                 "tasks": [t["text"] for t in ir["implementation_tasks"]]}
        for s, gloss, key in SEPHIROTH:
            L += [f"## {s} — {gloss}"] + [f"- {x}" for x in place.get(key, []) if x] + [""]
        L += ["## The working, in ceremonial order"] + [f"{i}. **{n}**: {d}" for i, (n, d) in enumerate(CEREMONY, 1)]
    return "\n".join(L) + "\n"

def mermaid(ir):
    L = ["graph TD"]
    for t in ir["implementation_tasks"]:
        L.append(f'  {t["id"].replace("-", "_")}["{t["id"]}: {t["text"][:40]}"]')
        for d in t["after"]: L.append(f'  {d.replace("-", "_")} --> {t["id"].replace("-", "_")}')
    return "\n".join(L) + "\n"

def traceability(ir):
    rows = ["requirement,status,tasks,tests,artifacts"]
    for r in ir["requirements"]:
        ts = [t for t in ir["implementation_tasks"] if r["id"] in t["requirements"]]
        rows.append(",".join([r["id"], r["status"], " ".join(t["id"] for t in ts), " ".join(x["id"] for x in ir["acceptance_tests"] if x["requirement"] == r["id"]),
                              " ".join(a for t in ts for a in t["artifacts"])]))
    return "\n".join(rows) + "\n"

def coverage(prompt_text):
    """Structural coverage of the 8 phases in a rendered prompt (counts sections/markers, not model quality)."""
    markers = {"intent": r"goal|kether", "classification": r"chokmah|classif|task", "context": r"constraint|source|binah", "architecture": r"requirement|tiphareth",
               "capability": r"chesed|capabilit|should|could", "robustness": r"permission|geburah|rollback|licen", "evaluation": r"acceptance|test|hod", "optimisation": r"receipt|blocked|deferred|closing"}
    t = prompt_text.lower(); return {k: bool(re.search(p, t)) for k, p in markers.items()}

def cmd_compile(spec_path, out, mode="both"):
    spec = json.load(open(spec_path)); ir = compile_ir(spec); os.makedirs(out, exist_ok=True)
    json.dump(ir, open(f"{out}/ir.json", "w"), indent=1, ensure_ascii=False)
    modes = ["conventional", "hermetic"] if mode == "both" else [mode]
    report = {}
    for m in modes:
        p = render(ir, m); open(f"{out}/prompt_{m}.md", "w").write(p); report[m] = coverage(p)
    open(f"{out}/task_dag.mmd", "w").write(mermaid(ir)); open(f"{out}/traceability.csv", "w").write(traceability(ir))
    json.dump({"structural_coverage": report, "note": "Coverage of the 8 pipeline phases by section markers; not a measure of model output quality.",
               "spec_sha": h(json.dumps(spec, sort_keys=True))}, open(f"{out}/compare.json", "w"), indent=1)
    print(json.dumps({"ok": ir["lint"]["ok"], "issues": ir["lint"]["issues"], "coverage": report}, indent=1, ensure_ascii=False))
    return ir

def cmd_status(ir_path, updates):
    ir = json.load(open(ir_path))
    for u in updates:
        k, v = u.split("="); assert v in ("planned", "built", "blocked", "deferred"), v
        next(r for r in ir["requirements"] if r["id"] == k)["status"] = v
    ir["lint"] = lint(ir); json.dump(ir, open(ir_path, "w"), indent=1, ensure_ascii=False)
    open(os.path.join(os.path.dirname(ir_path), "traceability.csv"), "w").write(traceability(ir)); print(ir["lint"])

if __name__ == "__main__":
    a = sys.argv[1:]
    if not a: print(__doc__); sys.exit(1)
    if a[0] == "compile": cmd_compile(a[1], a[2], a[4] if len(a) > 4 and a[3] == "--mode" else "both")
    elif a[0] == "lint": print(json.dumps(lint(json.load(open(a[1]))), indent=1))
    elif a[0] == "status": cmd_status(a[1], a[2:])
    else: print(__doc__); sys.exit(1)
