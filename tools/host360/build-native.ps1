# Builds libpacific360.so (ARMv7) with the NDK and copies it, plus the libvrapi loader, into the module's jniLibs.
# Needs (outside the repo, never committed):
#   $env:USERPROFILE\pacific-env\ndk\android-ndk-r25c       Android NDK
#   $env:USERPROFILE\pacific-env\dl\vrapi-headers\...       VrApi headers (Oculus Mobile SDK)
#   work\vrapi\libvrapi.so                                   the loader pulled from the device: adb pull /system/lib/libvrapi.so
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$ndk = Join-Path $env:USERPROFILE "pacific-env\ndk\android-ndk-r25c"
$inc = Join-Path $env:USERPROFILE "pacific-env\dl\vrapi-headers\ovr-mobile-sys-0.4.0\VrApi\Include"
$lib = Join-Path $root "work\vrapi"
$mod = Join-Path $root "android\pacific-host360\src\main"
foreach ($p in @($ndk, $inc, "$lib\libvrapi.so")) { if (-not (Test-Path $p)) { throw "missing: $p" } }
& "$ndk\ndk-build.cmd" -C "$mod" NDK_PROJECT_PATH="$mod\ndkbuild" APP_BUILD_SCRIPT="$mod\cpp\Android.mk" NDK_APPLICATION_MK="$mod\cpp\Application.mk" `
    PACIFIC_VRAPI_INC="$inc" PACIFIC_VRAPI_LIB="$lib" NDK_LIBS_OUT="$mod\jniLibs" NDK_OUT="$mod\ndkbuild\obj"
if ($LASTEXITCODE -ne 0) { throw "ndk-build failed" }
Copy-Item "$lib\libvrapi.so" "$mod\jniLibs\armeabi-v7a\libvrapi.so" -Force
Get-ChildItem "$mod\jniLibs\armeabi-v7a" | Select Name, Length
