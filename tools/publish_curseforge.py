"""
Uploads a VoxPaint mod jar to CurseForge using the CurseForge Upload API.

Usage:
    python tools/publish_curseforge.py <project_id> [--jar build/libs/voxpaint-2.0.0-26.3.jar] [--release-type beta] [--dry-run]

Token lookup order:
    1. Environment variable CURSEFORGE_TOKEN
    2. curseforge_token=... in ~/.gradle/gradle.properties
"""
import argparse
import json
import os
import pathlib
import sys
import urllib.error
import urllib.request
import uuid

# Verified against https://minecraft.curseforge.com/api/game/versions on 2026-11-27:
# 17045 = Minecraft 26.3 (version type 88556), 10150 = NeoForge, 14454 = Java 25, 9638 = Client, 9639 = Server
GAME_VERSIONS_26_3_NEOFORGE = [17045, 10150, 14454, 9638, 9639]

DEFAULT_CHANGELOG = """## VoxPaint 2.0.0 (Minecraft 26.3 / NeoForge)
- **Renamed to VoxPaint** (mod ID `voxpaint`), inspired by *Voxium* by @BorgesDev.
- **Focused solely on painting:** removed the Artisan's Chisel tool, patterns, tags, and related code for a cleaner, dedicated block-painting mod.
- Updated config (`voxpaint-server.toml`), tags (`#voxpaint:unpaintable`, `#voxpaint:use_block_first`), datapack palettes (`data/<namespace>/voxpaint/palettes/*.json`), and Java API (`com.voxpaint.api.VoxPaintAPI`, `BlockPaintEvent`).
"""


def load_token() -> str:
    env = os.environ.get("CURSEFORGE_TOKEN", "").strip()
    if env:
        return env
    props_path = pathlib.Path.home() / ".gradle" / "gradle.properties"
    if props_path.is_file():
        for line in props_path.read_text(encoding="utf-8").splitlines():
            if line.strip().startswith("curseforge_token="):
                val = line.split("=", 1)[1].strip()
                if val:
                    return val
    raise RuntimeError("CurseForge API token not found in CURSEFORGE_TOKEN or ~/.gradle/gradle.properties (curseforge_token)")


def find_default_jar(root: pathlib.Path) -> pathlib.Path:
    libs = root / "build" / "libs"
    jars = sorted(libs.glob("voxpaint-*.jar"))
    if not jars:
        raise FileNotFoundError(f"No voxpaint-*.jar found in {libs}; run ./gradlew build first.")
    return jars[-1]


def build_multipart(boundary: str, metadata: dict, jar_path: pathlib.Path) -> bytes:
    b = boundary.encode("ascii")
    meta_bytes = json.dumps(metadata, ensure_ascii=False).encode("utf-8")
    jar_bytes = jar_path.read_bytes()

    parts = [
        b"--" + b + b"\r\n"
        b'Content-Disposition: form-data; name="metadata"\r\n'
        b"Content-Type: application/json; charset=utf-8\r\n\r\n" + meta_bytes + b"\r\n",
        b"--" + b + b"\r\n"
        b'Content-Disposition: form-data; name="file"; filename="' + jar_path.name.encode("utf-8") + b'"\r\n'
        b"Content-Type: application/java-archive\r\n\r\n" + jar_bytes + b"\r\n",
        b"--" + b + b"--\r\n",
    ]
    return b"".join(parts)


def main() -> int:
    root = pathlib.Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(description="Publish VoxPaint build to CurseForge.")
    parser.add_argument("project_id", type=int, help="Numeric CurseForge project ID (from authors.curseforge.com)")
    parser.add_argument("--jar", type=pathlib.Path, default=None, help="Path to mod jar")
    parser.add_argument("--release-type", choices=["alpha", "beta", "release"], default="beta")
    parser.add_argument("--dry-run", action="store_true", help="Validate token, jar, and payload without uploading")
    args = parser.parse_args()

    token = load_token()
    jar_path = args.jar if args.jar else find_default_jar(root)
    if not jar_path.is_file():
        raise FileNotFoundError(f"Jar not found: {jar_path}")

    version_tag = jar_path.stem.removeprefix("voxpaint-")
    display_name = f"VoxPaint {version_tag} ({args.release_type.upper()} - NeoForge)"
    metadata = {
        "changelog": DEFAULT_CHANGELOG,
        "changelogType": "markdown",
        "displayName": display_name,
        "gameVersions": GAME_VERSIONS_26_3_NEOFORGE,
        "releaseType": args.release_type,
    }

    if args.dry_run:
        print(f"[DRY RUN] Token loaded (len={len(token)}), jar={jar_path} ({jar_path.stat().st_size} bytes)")
        print(f"[DRY RUN] Target: https://minecraft.curseforge.com/api/projects/{args.project_id}/upload-file")
        print("[DRY RUN] Metadata:", json.dumps(metadata, indent=2))
        return 0

    if args.project_id <= 0:
        print("Error: provide a valid positive numeric CurseForge project_id.", file=sys.stderr)
        return 2

    boundary = f"----VoxPaintBoundary{uuid.uuid4().hex}"
    body = build_multipart(boundary, metadata, jar_path)
    url = f"https://minecraft.curseforge.com/api/projects/{args.project_id}/upload-file"
    req = urllib.request.Request(
        url,
        data=body,
        method="POST",
        headers={
            "X-Api-Token": token,
            "Content-Type": f"multipart/form-data; boundary={boundary}",
            "Content-Length": str(len(body)),
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=60) as resp:
            result = resp.read().decode("utf-8")
            print(f"Uploaded successfully ({resp.status}): {result}")
            return 0
    except urllib.error.HTTPError as err:
        err_body = err.read().decode("utf-8", errors="replace")
        print(f"CurseForge API error {err.code}: {err_body}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
