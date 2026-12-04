"""Publishes the built jar to Modrinth and CurseForge.

Reads tokens from ~/.config/threshold-publish.env (MODRINTH_TOKEN, CURSEFORGE_TOKEN,
CURSEFORGE_PROJECT_ID). Never prints tokens.

    python3 tools/publish.py modrinth     # create project (first time) + upload version
    python3 tools/publish.py curseforge   # upload file to the existing CurseForge project
"""
import json
import os
import subprocess
import sys
import tempfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
VERSION = next(l.split("=", 1)[1].strip() for l in open(os.path.join(ROOT, "gradle.properties")) if l.startswith("mod_version="))
JAR = os.path.join(ROOT, "build", "libs", f"threshold-{VERSION}.jar")
ICON = os.path.join(ROOT, "src", "main", "resources", "assets", "threshold", "icon.png")
CHANGELOG = open(os.path.join(ROOT, "release", f"CHANGELOG-{VERSION}.md")).read()
README = open(os.path.join(ROOT, "README.md")).read()
MC = "1.21.1"
UA = "Preston123451/Threshold/" + VERSION
FABRIC_API_MODRINTH = "P7dR8mSH"
MODMENU_MODRINTH = "mOgUt4GM"


def env():
    path = os.path.expanduser("~/.config/threshold-publish.env")
    vals = {}
    for line in open(path):
        if "=" in line and not line.startswith("#"):
            k, v = line.strip().split("=", 1)
            vals[k] = v.strip().strip('"')
    return vals


def curl(args, token_header):
    """Run curl with the auth header passed via a temp file so it never appears in ps/args."""
    with tempfile.NamedTemporaryFile("w", delete=False) as hf:
        hf.write(token_header + "\n")
        hfile = hf.name
    try:
        out = subprocess.run(["curl", "-sS", "-A", UA, "-H", f"@{hfile}", "-w", "\n%{http_code}", *args],
                             capture_output=True, text=True, check=True).stdout
    finally:
        os.unlink(hfile)
    body, code = out.rsplit("\n", 1)
    return int(code), body


def modrinth(tokens):
    auth = "Authorization: " + tokens["MODRINTH_TOKEN"]
    api = "https://api.modrinth.com/v2"
    code, body = curl([f"{api}/project/threshold"], auth)
    if code == 404:
        project = {
            "slug": "threshold", "title": "THRESHOLD", "project_type": "mod",
            "description": "Work for Threshold Recovery Corp.: get sent into the Backrooms with a bodycam, get footage, get out, survive the nightmares.",
            "body": README, "categories": ["adventure", "mobs", "worldgen"], "additional_categories": [],
            "client_side": "required", "server_side": "required",
            "license_id": "LicenseRef-All-Rights-Reserved",
            "source_url": "https://github.com/Preston123451/Threshold",
            "issues_url": "https://github.com/Preston123451/Threshold/issues",
            "is_draft": True, "initial_versions": [],
        }
        code, body = curl(["-X", "POST", f"{api}/project", "--form-string", "data=" + json.dumps(project),
                           "-F", f"icon=@{ICON};type=image/png"], auth)
        if code >= 300:
            sys.exit(f"Modrinth project create failed ({code}): {body}")
        print("Modrinth: project created (draft)")
    elif code >= 300:
        sys.exit(f"Modrinth lookup failed ({code}): {body}")
    project_id = json.loads(body)["id"] if code < 300 else None
    if project_id is None:
        _, body = curl([f"{api}/project/threshold"], auth)
        project_id = json.loads(body)["id"]

    version = {
        "name": f"THRESHOLD {VERSION}", "version_number": VERSION, "changelog": CHANGELOG,
        "dependencies": [{"project_id": FABRIC_API_MODRINTH, "dependency_type": "required"},
                         {"project_id": MODMENU_MODRINTH, "dependency_type": "optional"}],
        "game_versions": [MC], "version_type": "beta", "loaders": ["fabric"], "featured": True,
        "project_id": project_id, "file_parts": ["file"], "primary_file": "file",
    }
    code, body = curl(["-X", "POST", f"{api}/version", "--form-string", "data=" + json.dumps(version),
                       "-F", f"file=@{JAR};type=application/java-archive"], auth)
    if code >= 300:
        sys.exit(f"Modrinth version upload failed ({code}): {body}")
    print(f"Modrinth: uploaded {VERSION}")
    code, body = curl(["-X", "PATCH", f"{api}/project/{project_id}", "-H", "Content-Type: application/json",
                       "--data", json.dumps({"requested_status": "approved", "status": "processing"})], auth)
    print("Modrinth: submitted for review" if code < 300 else f"Modrinth: submit for review failed ({code}): {body}")
    print("https://modrinth.com/mod/threshold")


def curseforge(tokens):
    auth = "X-Api-Token: " + tokens["CURSEFORGE_TOKEN"]
    pid = tokens["CURSEFORGE_PROJECT_ID"]
    code, body = curl(["https://minecraft.curseforge.com/api/game/versions"], auth)
    if code >= 300:
        sys.exit(f"CurseForge versions lookup failed ({code}): {body}")
    versions = json.loads(body)
    code, body = curl(["https://minecraft.curseforge.com/api/game/version-types"], auth)
    types = {t["id"]: t["slug"] for t in json.loads(body)}
    wanted = []
    for v in versions:
        slug = types.get(v["gameVersionTypeID"], "")
        if (v["name"] == MC and slug.startswith("minecraft-1-21")) or (v["name"] == "Fabric" and slug == "modloader") \
                or (v["name"] in ("Client", "Server") and slug == "environment") or (v["name"] == "Java 21" and slug == "java"):
            wanted.append(v["id"])
    meta = {
        "changelog": CHANGELOG, "changelogType": "markdown", "displayName": f"THRESHOLD {VERSION}",
        "gameVersions": wanted, "releaseType": "beta",
        "relations": {"projects": [{"slug": "fabric-api", "type": "requiredDependency"},
                                   {"slug": "modmenu", "type": "optionalDependency"}]},
    }
    code, body = curl(["-X", "POST", f"https://minecraft.curseforge.com/api/projects/{pid}/upload-file",
                       "--form-string", "metadata=" + json.dumps(meta), "-F", f"file=@{JAR}"], auth)
    if code >= 300:
        sys.exit(f"CurseForge upload failed ({code}): {body}")
    print(f"CurseForge: uploaded {VERSION} (file id {json.loads(body).get('id')}); it appears after CurseForge's review")


if __name__ == "__main__":
    if not os.path.exists(JAR):
        sys.exit(f"Build the jar first: {JAR}")
    tokens = env()
    for target in sys.argv[1:] or ["modrinth", "curseforge"]:
        {"modrinth": modrinth, "curseforge": curseforge}[target](tokens)
