import json, os, sys, tempfile, unittest
sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import hpc

BASE = {"product": "P", "platform": "Android", "feature": "F", "idea": "Build a validated app screen from a source with sandbox permissions; assumptions clarified; untrusted input validated; priority on conflicts; handoff session state.",
        "requirements": [{"text": "parse the table", "acceptance": ["parse: 3 rows"]}, {"text": "show it", "acceptance": ["manual: visible"]}],
        "tasks": [{"text": "parser", "requirements": ["REQ-001"]}, {"text": "screen", "requirements": ["REQ-002"], "after": ["TASK-001"]}]}

class HpcTest(unittest.TestCase):
    def test_clean_spec_lints_ok_and_traces(self):
        ir = hpc.compile_ir(BASE)
        self.assertTrue(ir["lint"]["ok"], ir["lint"]); self.assertEqual([], ir["lint"]["issues"])
        self.assertEqual(["TASK-001", "TASK-002"], hpc.topo(ir["implementation_tasks"]))
        self.assertIn("REQ-001,planned,TASK-001,TEST-001-1", hpc.traceability(ir))
    def test_untraced_requirement_and_cycle_are_caught(self):
        s = json.loads(json.dumps(BASE)); s["tasks"][0]["after"] = ["TASK-002"]; s["requirements"].append({"text": "orphan", "acceptance": []})
        issues = hpc.compile_ir(s)["lint"]["issues"]
        self.assertTrue(any("cycle" in i for i in issues)); self.assertTrue(any("REQ-003: no acceptance" in i for i in issues))
        self.assertTrue(any("REQ-003: no task" in i for i in issues)); self.assertFalse(hpc.compile_ir(s)["lint"]["ok"])
    def test_blocked_requirement_needs_no_task(self):
        s = json.loads(json.dumps(BASE)); s["requirements"].append({"text": "later", "acceptance": ["manual: x"], "status": "deferred"})
        self.assertTrue(hpc.compile_ir(s)["lint"]["ok"])
    def test_both_modes_cover_all_phases(self):
        ir = hpc.compile_ir(BASE)
        for m in ("conventional", "hermetic"): self.assertTrue(all(hpc.coverage(hpc.render(ir, m)).values()), m)
        self.assertIn("Organising metaphor only", hpc.render(ir, "hermetic"))
    def test_compile_writes_package(self):
        d = tempfile.mkdtemp(); sp = os.path.join(d, "s.json"); json.dump(BASE, open(sp, "w"))
        hpc.cmd_compile(sp, os.path.join(d, "out"))
        self.assertEqual({"ir.json", "prompt_conventional.md", "prompt_hermetic.md", "task_dag.mmd", "traceability.csv", "compare.json"}, set(os.listdir(os.path.join(d, "out"))))
    def test_deck_importer_spec_is_clean(self):
        spec = json.load(open(os.path.join(os.path.dirname(__file__), "..", "specs", "deck_importer.json")))
        self.assertEqual([], hpc.compile_ir(spec)["lint"]["issues"])

if __name__ == "__main__": unittest.main()
