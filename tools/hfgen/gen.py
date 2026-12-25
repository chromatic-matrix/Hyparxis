# /// script
# dependencies = ["torch", "diffusers>=0.37", "transformers>=4.56", "accelerate", "huggingface_hub", "pillow", "safetensors", "sentencepiece"]
# ///
"""Makes one picture for every line of in/pNN.txt and saves them, 50 to a zip, in the same private repository.
Args: which model (klein or zimage), start, end, step (1 = every line), folder."""
import sys, time, io, zipfile, glob, os, threading
import torch
from huggingface_hub import HfApi, snapshot_download, hf_hub_url
REPO = "tonytiedyed94/hyparxis-pictures"
which, start, end, step, folder = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]), sys.argv[5]
api = HfApi()
root = snapshot_download(REPO, repo_type="dataset", allow_patterns="in/*")
rows = [l.rstrip("\n").split("\t", 1) for f in sorted(glob.glob(root + "/in/p??.txt")) for l in open(f, encoding="utf-8") if "\t" in l]
have = set(x.split("/")[-1] for x in api.list_repo_files(REPO, repo_type="dataset") if x.startswith(folder + "/"))
todo = rows[start:end:step]
STYLE = {
    "M": "A real handmade sacred object, photographed close as a museum treasure on dark stone in a candlelit temple, upright, whole and centred. ",
    "I": "A sacred image as a deep carved and painted relief in stone, gold leaf and lapis, upright, whole and centred. ",
    "V": "A visionary sacred world seen from inside it, luminous, three-dimensional, deep space, jewel colour, visionary art. ",
    "B": "This being itself, alive and majestic, or its ancient cult statue, full length in its own shrine or landscape, whole and centred. ",
    "S": "Inside the living scene of an old myth: cinematic, immersive, three-dimensional, dramatic sky and landscape, clear figures, no picture frame. "}
CELT = "ancient Celtic world, torcs, woven cloaks, spiral bronze, standing stones, oak forest and mist. "; NORSE = "Viking Age and Germanic world, carved timber halls, wool and fur, knotwork, fjord and winter light. "; GREEK = "ancient Greek world, painted marble temples, linen and bronze, olive groves and sea light. "; HEB = "ancient Israel and the old Jewish world, linen robes, desert, oil lamps, books; God is never shown, only light. "; MESO = "ancient Mesopotamia, ziggurats, glazed blue brick, horned crowns, fringed robes, reeds and rivers. "; INDIA = "ancient India, carved sandstone temples, silk, lotus and gold ornament. "
WORLD = {"M24MYT112": CELT, "M24MYT033": CELT, "M24MYT131": CELT, "M24MYT156": CELT, "M24MYT294": CELT, "NOR0005": CELT, "M24MYT226": NORSE, "M24MYT280": NORSE, "M24MYT284": NORSE, "M24MYT288": NORSE, "M24MYT301": NORSE, "NOR0002": NORSE, "NOR0014": NORSE, "M24MYT076": GREEK, "M24MYT206": GREEK, "PAN0001": GREEK, "M24AST073": GREEK, "M24AST176": GREEK, "M24MYT266": HEB, "M24MYT021": MESO, "M24MYT268": MESO, "M24AST203": INDIA, "M24AST251": INDIA,
    "M24MYT124": "old Romani tales of eastern Europe, painted wagons, campfires, forests, embroidered cloth, starry night. ", "M24MYT311": "ancient Mexico, Maya lands and the Andes, stepped pyramids, feather robes, jade and turquoise, rain forest and mountains. "}
END = " Ornate, divine, hyperrealistic, richly detailed, saturated jewel colours, worn warm gold, natural stone and cloth, one main light and deep shadow. Everyone modestly clothed. Purely pictorial, no lettering of any kind."
def prompt(code, text):
    bk, k = code.split("_")[0], code.split("_")[-1][0]
    return STYLE.get(k, STYLE["S"]) + (WORLD.get(bk, "") if k in "SB" else "") + text + END
from diffusers import DiffusionPipeline
if which == "klein":
    pipe = DiffusionPipeline.from_pretrained("black-forest-labs/FLUX.2-klein-4B", torch_dtype=torch.bfloat16); kw = dict(num_inference_steps=4, guidance_scale=1.0)
else:
    pipe = DiffusionPipeline.from_pretrained("Tongyi-MAI/Z-Image-Turbo", torch_dtype=torch.bfloat16); kw = dict(num_inference_steps=8, guidance_scale=0.0)
pipe.to("cuda"); pipe.set_progress_bar_config(disable=True)
W, H, B = 832, 1040, 4
print("ready", len(rows), "lines,", len(todo), "to make", flush=True)
def up(name, data):
    for t in range(4):
        try: api.upload_file(path_or_fileobj=data, path_in_repo=f"{folder}/{name}", repo_id=REPO, repo_type="dataset"); print("saved", name, len(data), flush=True); return
        except Exception as e: print("retry", name, str(e)[:120], flush=True); time.sleep(10 * (t + 1))
t0 = time.time(); made = 0; th = []
for i in range(0, len(todo), 40):
    part = todo[i:i + 40]; name = f"{which}_{start + i * step:04d}.zip"
    if name in have: continue
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_STORED) as z:
        for j in range(0, len(part), B):
            g = part[j:j + B]
            try: ims = pipe(prompt=[prompt(c, t) for c, t in g], width=W, height=H, generator=[torch.Generator("cuda").manual_seed(777 + start + i + j + n) for n in range(len(g))], **kw).images
            except Exception as e: print("failed", g[0][0], str(e)[:200], flush=True); continue
            for (c, _), im in zip(g, ims):
                o = io.BytesIO(); im.save(o, "WEBP", quality=80, method=4); z.writestr(c + ".webp", o.getvalue()); made += 1
    print(made, "made,", round((time.time() - t0) / max(made, 1), 2), "s each", flush=True)
    x = threading.Thread(target=up, args=(name, buf.getvalue())); x.start(); th.append(x)
for x in th: x.join()
print("DONE", made, flush=True)
