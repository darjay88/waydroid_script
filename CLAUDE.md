# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Python script that installs extras (GApps, microG, Magisk, ARM translation, Widevine, ...) into a Waydroid Android 11 or 13 system.

## Commands

```bash
python3 -m venv venv && venv/bin/pip install -r requirements.txt

sudo venv/bin/python3 main.py                           # interactive menu
sudo venv/bin/python3 main.py install gapps libndk      # one or more apps
sudo venv/bin/python3 main.py -a 11 install gapps       # -a must come BEFORE the subcommand; default is 13
sudo venv/bin/python3 main.py install mitm --ca-cert mycert.pem
sudo venv/bin/python3 main.py remove gapps              # alias: uninstall
sudo venv/bin/python3 main.py hack nodataperm           # or hidestatusbar
sudo venv/bin/python3 main.py certified                 # print the Android ID (Waydroid must be running)

nix build                                               # package.nix wraps main.py with lzip on PATH
```

There are no tests, linter config or CI. Every subcommand needs root and changes the host's real Waydroid install (`/var/lib/waydroid`), and finishes by running `waydroid upgrade -o`, which restarts the container. Only `--help` and argument parsing are safe to run as a check.

External tools: `lzip` (Android 11 GApps), `openssl` (mitm), `e2fsck`/`resize2fs` (non-overlay mode).

## Architecture

`main.py` turns the chosen app names into a list of component objects, prepares the target filesystem, calls `install()` or `uninstall()` on each, then calls `container.upgrade()`.

### Components (`stuff/`)

Each component subclasses `General` (`stuff/general.py`) and is mostly class attributes plus a `copy()` method:

- `install()` runs `download → extract → copy → extra1 → add_props → set_perm`
- `uninstall()` runs `remove → remove_props → extra2 → set_perm`

Attributes that drive this:

- `partition`: `"system"` or `"vendor"`; the subdirectory of `copy_dir` to write to, and which image gets resized
- `files`: paths relative to the partition (globs allowed). **This list is what uninstall deletes and what gets its permissions fixed**, so everything `copy()` writes must be listed here or removed in `extra2()`
- `dl_link`, `act_md5`, `dl_file_name`, `extract_to`: usually chosen in `__init__` from a `dl_links` table keyed by Android version and/or arch. `download()` loops until the MD5 matches, so a changed upstream file or wrong hash re-downloads forever. Update the URL and MD5 together
- `apply_props` (optional): written to `[properties]` in `waydroid.cfg`
- `skip_extract`: set to true for bare APKs

`Magisk` overrides the most: it checks a pinned SHA-256 (`act_sha256`) instead of an MD5 and stops with an error on a mismatch, has its own `set_path_perm`, clears its files from `/var/lib/waydroid/overlay_rw`, and writes to the user's Waydroid data directory.

### Two filesystem modes

`container.use_overlayfs()` reads `mount_overlays` from `waydroid.cfg`, and `General.copy_dir` depends on it:

- **Overlay**: files go to `/var/lib/waydroid/overlay`; the images are untouched.
- **Non-overlay**: `main.py` stops the container, grows `system.img`/`vendor.img` by 500 MB, and mounts them at `/tmp/waydroid`. Files that get replaced are really overwritten, so components must back up and restore originals themselves (see `Nodataperm`).

Any component change needs to work in both modes.

### Adding a component

Registration is manual, in several places in `main.py`: the import, the `if "<name>" in app` chains in both `install_app` and `remove_app` (or `hack_option`), the choice lists in `interact()`, and the separate choice lists and help text in `main()`.

## Known quirks

Existing behaviour that is easy to trip over:

- The menu and the CLI have different choices: `fdroidpriv` is only in the menu, `mitm` is only in the CLI, and the microG variant can only be picked in the menu (the CLI always uses `Standard`).
- `hack_option` ignores `-a`; hacks always use their Android 11 downloads.
- `remove_app` in non-overlay mode unmounts the images but never mounts them first.
- `Mitm` has no `files`, so removing it does nothing.
- `Logger` has `warning()`, not `warn()`.
- `install_app` refuses libndk and libhoudini together; `remove_app` allows both on purpose.
- `add_props` writes `resetprop.sh` to `/system/etc`, but `resetprop.rc` runs it from `/system/bin`, so it never runs. **Don't just fix the path:** on Android 13 the script running at boot puts `hwcomposer`/`surfaceflinger` in a crash loop and Waydroid never finishes starting (tried 2026-12-31). `init` already loads `/vendor/waydroid.prop` itself, so the script isn't needed there.
- `WAYDROID_CONFIG` is honoured in `tools/`, but `add_props`/`remove_props` hardcode `/var/lib/waydroid/waydroid.cfg`.
- The README is out of date in places: `main.py google` is now `certified`, and `nodataperm` goes under `hack`, not `install`.
