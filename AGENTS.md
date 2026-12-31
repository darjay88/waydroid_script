# Repository Guidelines

## Project Structure & Module Organization

This repository installs optional components into a host's Waydroid Android image. `main.py` provides the CLI and interactive menu. Component implementations live in `stuff/`; shared image, container, logging, and helper code lives in `tools/`. `assets/` contains documentation images, and `bin/` contains bundled `resetprop` binaries. `waydroid-test-app/` is a standalone Android smoke-test app.

## Build, Test, and Development Commands

Set up Python dependencies in a virtual environment:

```sh
python3 -m venv venv
venv/bin/pip install -r requirements.txt
```

`venv/bin/python3 main.py --help` is a safe CLI check. `nix build` builds the Nix package. Install, uninstall, and hack subcommands require root and modify the host's Waydroid installation; use them only on a system intended for that operation. The Android smoke test can be built from its directory with `gradle assembleDebug` when its Android SDK and Gradle dependencies are installed.

## Coding Style & Naming Conventions

Follow the surrounding Python style: four-space indentation, `PascalCase` component classes, and `snake_case` functions and variables. Keep component-specific behavior in `stuff/` and shared mechanics in `tools/`. Keep Android app code and build files inside `waydroid-test-app/`. Do not add dependencies unless the feature needs them, and update `requirements.txt` or Nix packaging when adding Python runtime requirements.

## Testing Guidelines

There is no checked-in automated test suite or lint configuration. For safe changes, run `venv/bin/python3 main.py --help` and inspect the diff. Do not exercise installation commands on a real Waydroid host as a routine test; those commands change system images and may restart the container. For Android app changes, build with `gradle assembleDebug` when the local Android toolchain is available.

## Commit & Pull Request Guidelines

Recent commits use short imperative summaries, sometimes with a scoped prefix such as `fix(nodataperm): ...`. Keep commits focused and describe the affected component. Pull requests should explain the behavior change, list relevant checks, link related issues, and include screenshots for visible UI changes.

## Security & Configuration

Never commit certificates, credentials, downloaded proprietary payloads, local SDK paths, or generated build output. Treat install and uninstall code as privileged: verify target paths and ensure cleanup behavior matches both overlay and non-overlay Waydroid modes.
