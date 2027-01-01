"""Boots the dev client to the title screen and fails on any warning or error about Roundtrip.

The GameTest server never loads models, textures, or sounds, so run this whenever assets or
client renderers change.

Usage (from the repo root):
    python3 scripts/client_log_check.py                    # Fabric client
    python3 scripts/client_log_check.py --loader neoforge  # NeoForge or Forge
"""

import argparse
import os
import queue
import re
import signal
import subprocess
import sys
import threading
import time
from pathlib import Path

MOD_ID = "roundtrip"
LOADERS = ("fabric", "neoforge", "forge")
BOOT_TIMEOUT_SECONDS = 300
LOADED_MARKER = "textures/atlas/blocks.png-atlas"
SETTLE_SECONDS = 5
ENTRY_START = re.compile(r"^\[\d{2}:\d{2}:\d{2}\] \[[^\]]+/(\w+)\]")


def entries(lines: list[str]) -> list[str]:
    grouped: list[str] = []
    for line in lines:
        if ENTRY_START.match(line) or not grouped:
            grouped.append(line)
        else:
            grouped[-1] += line
    return grouped


# Minecraft 1.21.1 logs this for every mod entity type on Fabric. The boomerang has no older save
# format to upgrade, so it is harmless.
KNOWN_HARMLESS = f"No data fixer registered for {MOD_ID}:"


def is_problem(entry: str) -> bool:
    match = ENTRY_START.match(entry)
    if not match or match.group(1) not in ("WARN", "ERROR"):
        return False
    sanitized = entry.replace(str(Path.cwd()), "")
    return MOD_ID in sanitized and KNOWN_HARMLESS not in sanitized


def pump(stream, into: queue.Queue) -> None:
    for line in stream:
        into.put(line)
    into.put(None)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--loader", choices=LOADERS, default="fabric")
    args = parser.parse_args()

    env = os.environ.copy()
    jdk21 = Path("/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home")
    if "JAVA_HOME" not in env and jdk21.is_dir():
        env["JAVA_HOME"] = str(jdk21)

    client = subprocess.Popen(
        ["./gradlew", f":{args.loader}:runClient", "--console=plain"],
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        env=env,
        start_new_session=True,
    )
    lines: queue.Queue[str | None] = queue.Queue()
    threading.Thread(target=pump, args=(client.stdout, lines), daemon=True).start()
    log: list[str] = []
    initialized = loaded = False
    deadline = time.time() + BOOT_TIMEOUT_SECONDS
    try:
        while (remaining := deadline - time.time()) > 0:
            try:
                line = lines.get(timeout=remaining)
            except queue.Empty:
                break
            if line is None:
                break
            log.append(line)
            initialized |= "Roundtrip initializing" in line
            if initialized and not loaded and LOADED_MARKER in line:
                loaded = True
                deadline = time.time() + SETTLE_SECONDS
    finally:
        try:
            os.killpg(client.pid, signal.SIGTERM)
        except (ProcessLookupError, PermissionError):
            pass
        client.wait(timeout=60)

    problems = [entry.rstrip() for entry in entries(log) if is_problem(entry)]
    for problem in problems:
        print(f"FAIL: {problem}")
    if not loaded:
        print("".join(log[-60:]))
        print("FAIL: client never reached the title screen")
        return 1
    print("pass: client reached the title screen" + ("" if problems else " with no warnings for " + MOD_ID))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
