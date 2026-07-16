{
  description = "MakeACopy Android dev environment";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";
  };

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";

      pkgs = import nixpkgs {
        inherit system;
        config = {
          allowUnfree = true;
          android_sdk.accept_license = true;
        };
      };

      androidComposition = pkgs.androidenv.composeAndroidPackages {
        cmdLineToolsVersion = "11.0";
        platformToolsVersion = "35.0.2";

        # AGP 8.12 uses build-tools 35.0.0 for aapt2; platform 36 for compilation.
        # Platform 35 is included for the emulator system image (android-35 is stable).
        buildToolsVersions = [ "35.0.0" ];
        platformVersions   = [ "36" "35" ];

        includeNDK    = true;
        ndkVersion    = "28.0.13004108";
        includeCmake  = false;

        includeEmulator     = true;
        includeSystemImages = true;
        systemImageTypes    = [ "default" ];
        abiVersions         = [ "x86_64" ];

        extraLicenses = [
          "android-sdk-license"
          "android-sdk-preview-license"
          "android-sdk-arm-dbt-license"
        ];
      };

      androidSdk = androidComposition.androidsdk;

      # FHS lets NDK binaries (strip, llvm-*) resolve their glibc paths on NixOS.
      fhs = pkgs.buildFHSEnv {
        name = "makeacopy-fhs";
        targetPkgs = p: with p; [
          jdk21_headless
          android-tools
          git
          bashInteractive
          unzip
          zlib
          libcxx
          ncurses5
          cmake
          ninja
          (python3.withPackages (ps: [ ps.flatbuffers ps.setuptools ]))
          gnumake
          which
        ];
        profile = ''
          export IN_MAKEACOPY_FHS=1
          export JAVA_HOME="${pkgs.jdk21_headless}"
          export ANDROID_HOME="${androidSdk}/libexec/android-sdk"
          export ANDROID_SDK_ROOT="$ANDROID_HOME"
          export ANDROID_NDK_HOME="${androidSdk}/libexec/android-sdk/ndk/28.0.13004108"
          export ANDROID_NDK="$ANDROID_NDK_HOME"
          export GRADLE_OPTS="-Dorg.gradle.project.android.aapt2FromMavenOverride=${androidSdk}/libexec/android-sdk/build-tools/35.0.0/aapt2"
          [ -f gradlew ] && chmod +x gradlew
        '';
        runScript = pkgs.writeShellScript "makeacopy-fhs-run" ''
          if [[ $# -eq 0 ]]; then
            exec bash
          else
            exec "$@"
          fi
        '';
      };

    in {
      packages.${system} = {
        inherit androidSdk;
        default = androidSdk;
      };

      devShells.${system}.default = pkgs.mkShell {
        packages = [ fhs androidSdk pkgs.android-tools ];

        shellHook = ''
          export ANDROID_HOME="${androidSdk}/libexec/android-sdk"
          export ANDROID_SDK_ROOT="$ANDROID_HOME"

          # Keep local.properties pointed at the current Nix SDK derivation.
          ${pkgs.gnused}/bin/sed -i \
            -e 's|^sdk\.dir=.*|sdk.dir=${androidSdk}/libexec/android-sdk|' \
            -e '/^ndk\.dir=/d' \
            local.properties 2>/dev/null || true
          grep -q '^sdk\.dir=' local.properties 2>/dev/null || \
            echo 'sdk.dir=${androidSdk}/libexec/android-sdk' >> local.properties

          if [[ -z "$IN_MAKEACOPY_FHS" ]]; then
            if [[ $- == *i* ]]; then
              echo "Entering MakeACopy FHS dev shell..."
              exec makeacopy-fhs
            fi
          else
            echo ""
            echo "MakeACopy — Android devShell (FHS)"
            echo "  ANDROID_SDK_ROOT = $ANDROID_SDK_ROOT"
            echo "  JAVA_HOME        = $JAVA_HOME"
            echo ""
            echo "Build:              ./gradlew assemblePaddleDebug"
            echo "Compile check:      ./gradlew compilePaddleDebugJavaWithJavac"
            echo "Install (device):   make install"
            echo "Install (emulator): make install-emulator"
            echo ""
          fi
        '';
      };
    };
}
