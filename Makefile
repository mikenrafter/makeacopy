.PHONY: build install install/emulator install-emulator emulator logs crash clear-logs \
        ensure-opencv ensure-ort ensure-externals

# ── External prerequisites ──────────────────────────────────────────────────
# Sentinels: these files must exist for a fully-functional APK.
# If absent, the corresponding build script is run automatically.

OPENCV_SENTINEL := app/src/main/jniLibs/arm64-v8a/libopencv_java4.so
ORT_SENTINEL    := $(firstword $(wildcard app/libs/onnxruntime-android-*.aar))

ensure-opencv:
	@if [ ! -f "$(OPENCV_SENTINEL)" ]; then \
		echo "--- OpenCV native libs not found. Building from source (this takes a while)..."; \
		git submodule update --init external/opencv && \
		$(RUN) bash scripts/build_opencv_android.sh && \
		bash scripts/prepare_opencv.sh && \
		echo "--- OpenCV ready."; \
	fi

ensure-ort:
	@if [ -z "$(ORT_SENTINEL)" ]; then \
		echo "--- ONNX Runtime AAR not found. Building from source (this takes a while)..."; \
		git submodule update --init external/onnxruntime && \
		$(RUN) bash scripts/build_minimal_onnxruntime.sh && \
		echo "--- ONNX Runtime ready."; \
	fi

ensure-externals: ensure-opencv ensure-ort

# ── Build targets ───────────────────────────────────────────────────────────

# Preserve the caller's graphical session when entering nix develop.
SESSION_ENV = \
  DISPLAY="$$DISPLAY" \
  WAYLAND_DISPLAY="$$WAYLAND_DISPLAY" \
  XDG_RUNTIME_DIR="$$XDG_RUNTIME_DIR" \
  XDG_SESSION_TYPE="$$XDG_SESSION_TYPE" \
  XDG_CURRENT_DESKTOP="$$XDG_CURRENT_DESKTOP" \
  QT_QPA_PLATFORM="$$QT_QPA_PLATFORM"

# Route build targets through the FHS env so NDK/aapt2 binaries resolve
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

# Build the paddle-flavor debug APK
build: ensure-externals
	$(RUN) ./gradlew assemblePaddleDebug

# Install on a connected device
install: ensure-externals
	$(RUN) ./gradlew assemblePaddleDebug
	@apk_dir=app/build/outputs/apk/paddle/debug; \
	 apk="$$apk_dir/app-paddle-debug.apk"; \
	 if [ ! -f "$$apk" ]; then \
	   device_abi="$$(adb shell getprop ro.product.cpu.abi 2>/dev/null | tr -d '\r')"; \
	   echo "ABI splits detected; device ABI: $$device_abi"; \
	   apk="$$apk_dir/app-paddle-$$device_abi-debug.apk"; \
	   if [ ! -f "$$apk" ]; then \
	     apk="$$(find "$$apk_dir" -maxdepth 1 -name 'app-paddle-*-debug.apk' | head -1)"; \
	   fi; \
	 fi; \
	 if [ -z "$$apk" ] || [ ! -f "$$apk" ]; then \
	   echo "error: no APK found in $$apk_dir" >&2; exit 1; \
	 fi; \
	 echo "Installing $$(basename $$apk)..."; \
	 adb install -r "$$apk"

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

install/emulator install-emulator: ensure-externals
	@chmod +x scripts/emulator-install.sh
	$(RUN) bash scripts/emulator-install.sh

emulator:
	@chmod +x scripts/emulator-install.sh
	$(RUN) bash scripts/emulator-install.sh --no-install

# ── Logging & diagnostics ───────────────────────────────────────────────────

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
