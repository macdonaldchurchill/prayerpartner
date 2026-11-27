#!/usr/bin/env bash
# Permanent design rule R21: Poppins is the ONLY typeface in Prayer Partner.
# Fails if any source file uses another typeface, or if any font file other
# than the five bundled Poppins weights is added.
set -euo pipefail
cd "$(dirname "$0")/.."

failed=0
report() { echo "FAIL: $1" >&2; failed=1; }

# 1. Kotlin/Java must not use system or other font families.
if matches=$(grep -rnE 'FontFamily\.(Default|SansSerif|Serif|Monospace|Cursive)|Typeface\.(DEFAULT|SANS_SERIF|SERIF|MONOSPACE|create)|[Rr]oboto|[Aa]rial|[Hh]elvetica' \
    --include='*.kt' --include='*.java' app/src/main core/*/src/main 2>/dev/null); then
  report "non-Poppins typeface referenced in code:"; echo "$matches" >&2
fi

# 2. XML must only reference the Poppins font resources.
if matches=$(grep -rnE '(android:|app:)?fontFamily="[^"]*"' --include='*.xml' app/src/main core/*/src/main 2>/dev/null \
    | grep -vE 'fontFamily="@font/poppins"'); then
  report "XML fontFamily other than @font/poppins:"; echo "$matches" >&2
fi
if matches=$(grep -rnE 'android:typeface=' --include='*.xml' app/src/main core/*/src/main 2>/dev/null); then
  report "android:typeface used in XML:"; echo "$matches" >&2
fi

# 3. The only font files allowed are the five Poppins weights.
expected="poppins_light.ttf poppins_medium.ttf poppins_regular.ttf"
actual=$(find app core -path '*/src/main/*' \( -name '*.ttf' -o -name '*.otf' -o -name '*.ttc' -o -name '*.woff*' \) -printf '%f\n' | sort | xargs)
if [[ "$actual" != "$expected" ]]; then
  report "unexpected font files. Expected: $expected  Found: $actual"
fi

# 4. Every text style in the type scale must be Poppins (checked by count of 'poppins(' calls).
styles=$(grep -c '\.poppins(FontWeight\.' core/designsystem/src/main/java/app/prayerhelper/android/core/designsystem/Type.kt || true)
if [[ "$styles" -ne 15 ]]; then
  report "expected all 15 Material text styles to be Poppins, found $styles"
fi

# 5. Only Light, Regular and Medium may be used: no bold, semibold or heavier weights anywhere in code.
if matches=$(grep -rnE 'FontWeight\.(SemiBold|Bold|ExtraBold|Black|W[6-9]00)|fontWeight *= *[6-9]00' --include='*.kt' app/src/main core/*/src/main 2>/dev/null); then
  report "weights heavier than Medium are not allowed:"; echo "$matches" >&2
fi

if [[ $failed -ne 0 ]]; then exit 1; fi
echo "PASS: Poppins is the only typeface (3 bundled weights: Light, Regular, Medium; 15/15 text styles)."
