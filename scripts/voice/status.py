#!/usr/bin/env python3
"""Step 5: Gemini batch progress report."""
from common import *


def main():
    st = load_gemini_state()
    units = load_texts()
    keys = {u["key"] for u in units}
    done = [k for k in st["done"] if k in keys]
    stuck = [k for k in keys if st["failed"].get(k, 0) >= 4 and k not in st["done"]]
    failed = [k for k in keys if 0 < st["failed"].get(k, 0) < 4 and k not in st["done"]]
    pending = len(keys) - len(done)
    open_b = [n for n, s in st["batches"].items() if s == "open"]
    waiting = [n for n in open_b if not (INCOMING / f"{n}.wav").exists()]
    ready_split = len(open_b) - len(waiting)
    mb = sum(st["done"][k]["bytes"] for k in done) / 1e6
    print(f"workspace     : {GEMINI}")
    print(f"units total   : {len(keys)}")
    print(f"done          : {len(done)}")
    print(f"pending       : {pending} (failed once+: {len(failed)}, stuck: {len(stuck)})")
    print(f"open batches  : {len(open_b)} ({len(waiting)} need audio, {ready_split} ready to split)")
    print(f"clip size     : {mb:.2f} MB")
    if pending and not open_b:
        print("Run make_batches.py to batch the pending units.")


if __name__ == "__main__":
    main()
