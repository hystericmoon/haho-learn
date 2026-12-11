#!/usr/bin/env python3
"""Step 5: progress report."""
from common import *


def main():
    st = load_state()
    units = load_texts()
    keys = {u["key"] for u in units}
    done = [k for k in st["done"] if k in keys]
    stuck = [k for k in keys if st["failed"].get(k, 0) >= 4 and k not in st["done"]]
    failed = [k for k in keys if 0 < st["failed"].get(k, 0) < 4 and k not in st["done"]]
    pending = len(keys) - len(done)
    open_b = [n for n, s in st["batches"].items() if s == "open"]
    waiting = [n for n in open_b if not (INCOMING / f"{n}.wav").exists()]
    mb = sum(st["done"][k]["bytes"] for k in done) / 1e6
    print(f"units total   : {len(keys)}")
    print(f"done          : {len(done)}")
    print(f"pending       : {pending} (of which failed once or more: {len(failed)}, stuck: {len(stuck)})")
    print(f"open batches  : {len(open_b)} ({len(waiting)} still need audio = API requests left)")
    print(f"clip size     : {mb:.2f} MB")
    if pending and not waiting:
        print("Run make_batches.py to batch the pending units.")


if __name__ == "__main__":
    main()
