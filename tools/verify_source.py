#!/usr/bin/env python3
"""Offline structural checks for the Meteor Ultimate source archive."""
from pathlib import Path
import json
import sys

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src/main/java/dev/meteorultimate"
META = ROOT / "src/main/resources/fabric.mod.json"

errors = []
try:
    metadata = json.loads(META.read_text(encoding="utf-8"))
except json.JSONDecodeError as exc:
    print("FAIL")
    print(f" - fabric.mod.json is not valid JSON: {exc}")
    sys.exit(1)

if metadata.get("id") != "meteor_ultimate":
    errors.append("Unexpected Fabric mod id")
if metadata.get("depends", {}).get("minecraft") != "1.21.4":
    errors.append("Minecraft dependency is not pinned to 1.21.4")
if "${" in str(metadata.get("version", "")):
    errors.append("fabric.mod.json version is an unexpanded placeholder")

main = (SRC / "MeteorUltimate.java").read_text(encoding="utf-8")
modules = [
    "AutoSellGui", "WorldExplorer", "SurvivalMonitor", "WaypointBeacon",
    "WaypointManager", "SessionStats", "InventoryMonitor", "ResourceCounter", "CoordinateHud",    "UltimatePanic", "PerformanceMonitor",
]
for name in modules:
    path = SRC / "modules" / f"{name}.java"
    if not path.is_file():
        errors.append(f"Missing module source: {path.name}")
    if f"new {name}()" not in main:
        errors.append(f"Module is not registered: {name}")

sell = (SRC / "modules/AutoSellGui.java").read_text(encoding="utf-8")

# Guards that every version of Auto Sell must keep.
for required in ["allowedItems.get().isEmpty()", "blockedItems.get().contains", "protectHotbar.get()"]:
    if required not in sell:
        errors.append(f"AutoSell safety guard missing: {required}")

# A preview guard must exist: the old previewOnly setting or the newer Preview mode.
if "previewOnly.get()" not in sell and "Mode.Preview" not in sell:
    errors.append("AutoSell preview guard missing (previewOnly or Mode.Preview)")

explorer = (SRC / "modules/WorldExplorer.java").read_text(encoding="utf-8")
if "ChunkStatus.FULL, false" not in explorer:
    errors.append("WorldExplorer must only inspect already-loaded chunks")

if errors:
    print("FAIL")
    for error in errors:
        print(" -", error)
    sys.exit(1)
print(f"PASS: metadata, {len(modules)} module sources/registrations, AutoSell guards, loaded-chunk guard")
