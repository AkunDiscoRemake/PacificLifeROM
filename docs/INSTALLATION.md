# Installation guide (English)

> The full, explained Portuguese guide is [INSTALLATION_PT-BR.md](INSTALLATION_PT-BR.md). This is the short version.
> **This flow rewrites partitions of your Oculus Go.** It was run **once**, on one device (build `20480400000200000`,
> Android 7.1.1, bootloader already unlocked). Nothing here was tested on other units. Do not run it blindly.

**Requirements:** Oculus Go with an **unlocked bootloader** (Meta's official procedure), Meta's *Oculus Go SW Unlock* package
(`unlocked_build.zip`, you download it; it is not redistributed), Windows 11 + WSL2 (Ubuntu), a USB **data** cable, battery ≥ 50%.

**Pre-checks (read-only):** `adb shell getprop ro.product.device` → `pacific`, `ro.build.version.release` → `7.1.1`,
`ro.boot.flash.locked` → `0`. If locked, stop.

**Build (flashes nothing):** extract the OTA (`payload_dumper`), run the upstream `build_all.sh host`, connect the headset to WSL with
`usbipd`, `adb root`, run `build_all.sh device` with **`MAGISK_VER=v30.7`** (v31.1 failed), then inject our priv-app
(`tools/run-inject.sh`) and generate the Magisk boot (`tools/run-bootpatch.sh`). Verify every image by SHA-256.

**Flash (destructive), with the headset in the bootloader, using Windows `fastboot.exe`:**
```
fastboot flash system_a stock_system.img   &  fastboot flash boot_a stock_boot.img     # stock fallback FIRST
fastboot flash system_b pacific_system.img &  fastboot flash boot_b pacific_boot.img
fastboot set_active b
fastboot reboot
```
Never use `fastboot -w` (wipes user data). Never write `aboot`, `xbl`, `splash`, `modem`, `persist` or calibration partitions.

**First boot:** ~30 s plus one automatic Magisk reboot. Check `su -c id` and the offline library.
**Recovery:** `fastboot set_active a` boots the stock slot (tested). See [RECOVERY.md](RECOVERY.md).
