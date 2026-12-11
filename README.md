# krnlroot Manager (`v0.2.0-guarded`)

A safety-first KernelSU LKM preflight wrapper, module compatibility inspector (**Krnlspect**), and anti-bootloop guard (**Panic-Guard**) for Android.

> **KERNEL COMPATIBILITY WARNING**
> This release is built specifically for **`android12-5.10` (`aarch64`)** GKI kernels.
> Do **not** attempt to run handoff on `android12-5.4`, `android13-5.15`, `android14-6.1`, or `android15-6.6` devices. Releases for additional Android 13–15 kernels may come later.

---

## Key Features
* **Krnlspect (`.ko` Compatibility Inspector):** Validates ELF magic (`\x7fELF`), `aarch64` architecture, and `vermagic` GKI strings in user space before execution—displaying light blue **`Compatible`** or turquoise **`Incompatible`** directly inside the path bar.
* **Panic-Guard Lockfile:** Arms a session guard file before execution and automatically locks out repeat runs if an unexpected crash or reboot occurs.
* **Non-Destructive & OEM-Friendly:** Operates strictly in user space and volatile memory without flashing `/boot`, `/init_boot`, or `/system` partitions, preserving Verified Boot (`vbmeta`) and hardware warranty fuses.
* **Native Device Probe (`--probe`):** Checks kernel release (`uname -r`), `MemAvailable`, and guard status prior to handoff.

## Project Structure
* `src/` & `include/` — Native C preflight engine, `Panic-Guard` lockfile logic, and LKM handoff CLI (`libkrnlroot.so`).
* `app/` — Android UI manager (`MainActivity.java` + `Krnlspect.java`) with native `ACTION_OPEN_DOCUMENT` `.ko` file picker.
* `release/krnlroot.apk` — Prebuilt signed APK for `android12-5.10` (`arm64-v8a`).
