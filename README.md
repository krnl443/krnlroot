# krnlroot

A safety-first Android GKI / KernelSU preflight guard, diagnostic utility, and LKM compatibility inspector (`krnlspect`).

## Features
- **krnlspect Inspector:** Verifies `.ko` ELF magic headers, `aarch64` architecture, and `vermagic` KMI compatibility against the running kernel (`Os.uname()`) in user space before execution.
- **Native File Picker:** Copies selected `.ko` modules safely into app cache (`ACTION_OPEN_DOCUMENT`) without requiring broad storage permissions.
- **Panic-Guard Lockfile (`guard.c`):** Prevents automated crash loops by arming a lockfile prior to execution and requiring explicit `--disarm` or `--force` override after an interrupted session.
- **Device Probe (`--probe`):** Inspects kernel release, memory availability, and runtime environment state.

## Project Structure
- `app/` — Android UI (`MainActivity.java`, `Krnlspect.java`, XML layouts & resources)
- `include/` & `src/` — Native C preflight, guardrails, and LKM handoff CLI (`guard.c`, `handoff.c`)
- `Makefile` — Native ARM64 binary build rules
