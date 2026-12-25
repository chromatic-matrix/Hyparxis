# /// script
# dependencies = ["torch", "torchvision", "diffusers @ git+https://github.com/huggingface/diffusers", "transformers>=5.17", "accelerate", "huggingface_hub", "pillow", "safetensors", "sentencepiece"]
# ///
"""One high-quality picture for each line of in/<name>.txt with Qwen-Image-2.1 (40 steps); each is saved at once, so nothing is lost if the credit ends."""
import sys, io, time, torch
from huggingface_hub import HfApi, hf_hub_download
REPO = "tonytiedyed94/hyparxis-pictures"; name, folder, size = sys.argv[1], sys.argv[2], int(sys.argv[3])
api = HfApi(); rows = [l.rstrip("\n").split("\t", 1) for l in open(hf_hub_download(REPO, f"in/{name}.txt", repo_type="dataset"), encoding="utf-8") if "\t" in l]
have = {x for x in api.list_repo_files(REPO, repo_type="dataset") if x.startswith(folder + "/")}
from diffusers import QwenImage21Pipeline
pipe = QwenImage21Pipeline.from_pretrained("Qwen/Qwen-Image-2.1", torch_dtype=torch.bfloat16).to("cuda"); pipe.set_progress_bar_config(disable=True)
print("ready", len(rows), flush=True)
for i, (c, t) in enumerate(rows):
    f = f"{folder}/{c}.webp"
    if f in have: continue
    t0 = time.time()
    try:
        im = pipe(prompt=t, width=size, height=size, num_inference_steps=40, generator=torch.Generator("cuda").manual_seed(100 + i)).images[0].convert("RGB"); b = io.BytesIO(); im.save(b, "WEBP", quality=93)
        for k in range(3):
            try: api.upload_file(path_or_fileobj=b.getvalue(), path_in_repo=f, repo_id=REPO, repo_type="dataset"); break
            except Exception as e: print("retry", str(e)[:100], flush=True); time.sleep(8)
        print("made", c, round(time.time() - t0), "s", flush=True)
    except Exception as e: print("failed", c, str(e)[:200], flush=True)
