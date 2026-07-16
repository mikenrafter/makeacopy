.PHONY: build install install/emulator install-emulator emulator logs crash clear-logs

# Build the paddle-flavor debug APK
build:
	$(RUN) ./gradlew assemblePaddleDebug

# Install on a connected device
install:
	$(RUN) ./gradlew assemblePaddleDebug
	adb install -r app/build/outputs/apk/paddle/debug/app-paddle-debug.apk

# Build, boot (or reuse) the Android emulator, then install MakeACopy.
# Requires: nix develop shell (provides ANDROID_SDK_ROOT, adb, emulator, avdmanager).
# Must be launched from a desktop terminal (Wayland/X11). On Wayland, the Nix
# emulator requires QT_QPA_PLATFORM=xcb (set automatically by the script).
#
# install-emulator / install/emulator:
#   Boot (or reuse) emulator, build APK, and install it.
#   Usage: nix develop && make install-emulator
#
# emulator:
#   Boot the emulator only — no build, no install.
#   Usage: nix develop && make emulator
#
# Optional env vars (forwarded to scripts/emulator-install.sh):
#   MAKEACOPY_AVD_NAME                         default: makeacopy_test
#   MAKEACOPY_BOOT_SETTLE_SECONDS              default: 10
#   MAKEACOPY_EMULATOR_START_TIMEOUT_SECONDS   default: 300

# Preserve the caller's graphical session when entering nix develop.
SESSION_ENV = \
  DISPLAY="$$DISPLAY" \
  WAYLAND_DISPLAY="$$WAYLAND_DISPLAY" \
  XDG_RUNTIME_DIR="$$XDG_RUNTIME_DIR" \
  XDG_SESSION_TYPE="$$XDG_SESSION_TYPE" \
  XDG_CURRENT_DESKTOP="$$XDG_CURRENT_DESKTOP" \
  QT_QPA_PLATFORM="$$QT_QPA_PLATFORM"

# Route emulator targets through the FHS env so NDK/aapt2 binaries resolve
# their glibc paths correctly on NixOS.  Three cases:
#   1. Already in FHS (IN_MAKEACOPY_FHS set)   → run directly
#   2. In nix develop but not FHS              → wrap with makeacopy-fhs
#   3. Outside nix develop entirely            → enter nix develop, then FHS
ifeq ($(IN_MAKEACOPY_FHS),1)
  RUN =
else ifeq ($(IN_NIX_SHELL),)
  RUN = $(SESSION_ENV) nix develop --command makeacopy-fhs
else
  RUN = makeacopy-fhs
endif

install/emulator install-emulator:
	@chmod +x scripts/emulator-install.sh
	$(RUN) bash scripts/emulator-install.sh

emulator:
	@chmod +x scripts/emulator-install.sh
	$(RUN) bash scripts/emulator-install.sh --no-install

# Stream logcat filtered to MakeACopy tags. Ctrl-C to stop.
logs:
	adb logcat -v time \
		CameraFragment:D \
		CropFragment:D \
		TrapezoidSelectionView:D \
		OCRFragment:D \
		ExportFragment:D \
		ProfilesFragment:D \
		AndroidRuntime:E \
		*:S

# Dump the crash buffer only
crash:
	adb logcat -b crash -d

# Clear all logcat buffers
clear-logs:
	adb logcat -c
	@echo "Logcat cleared."
