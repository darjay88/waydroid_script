---
name: verify
description: Run main.py's real CLI/menu in a bwrap sandbox with a fake Waydroid, without root or touching the host install.
---

Covers overlay mode only: what gets downloaded, written, chmodded and removed.
It can't show whether Android boots, whether Zygisk starts, or non-overlay mode (needs real images and sudo).

```bash
W=$(mktemp -d); python3 -m venv $W/venv && $W/venv/bin/pip -q install -r requirements.txt
mkdir -p $W/{stub,shim,wd/overlay,wd/overlay_rw,data,cache}
printf '[waydroid]\nmount_overlays = True\n\n[properties]\n' > $W/wd/waydroid.cfg
printf '#!/bin/sh\necho "waydroid $*" >> /var/lib/waydroid/stub_calls.log\n' > $W/stub/waydroid; chmod +x $W/stub/waydroid
# a single-uid namespace can't chown to gid 2000
printf 'import os\nos.chown = lambda p, u, g, **k: os.stat(p) and None\n' > $W/shim/sitecustomize.py
box() { bwrap --unshare-user --uid 0 --gid 0 --unshare-pid --ro-bind / / --dev /dev --proc /proc \
  --tmpfs /var/lib --bind $W/wd /var/lib/waydroid --tmpfs /home --tmpfs /tmp \
  --bind $W/data /home/tester/.local/share/waydroid/data \
  --bind $W/cache /home/tester/.cache/waydroid-script/downloads \
  --ro-bind $W/venv /tmp/venv --ro-bind $W/stub /tmp/stub --ro-bind $W/shim /tmp/shim --ro-bind "$PWD" /tmp/app \
  --chdir /tmp/app --clearenv --setenv PATH /tmp/stub:/usr/bin:/bin --setenv TERM xterm-256color --setenv LANG C.UTF-8 \
  --setenv USER root --setenv SUDO_USER tester --setenv HOME /root --setenv PYTHONPATH /tmp/shim \
  --setenv PYTHONDONTWRITEBYTECODE 1 /tmp/venv/bin/python3 -W ignore main.py "$@"; }
box install magisk; find $W/wd/overlay $W/data -type f
```

- After `remove`, list `$W/wd/overlay`: anything left is missing from the component's `files`.
- `fdroidpriv` and the microG variants are menu-only: run `box` with no arguments inside `tmux -L <name>` and use `send-keys`.
- Use a separate `$W` per case to run cases in parallel.
- For a before/after comparison, `git archive <base> | tar x -C <dir>` and run `box` from there.
