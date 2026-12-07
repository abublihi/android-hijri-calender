#!/usr/bin/env bash
# Runs the end-to-end walk (app/src/androidTest/.../E2eTour.kt) on the running emulator for one screen,
# once per font size, and copies the pictures and reports to e2e-out/<screen>-font<size>/.
# Usage: run.sh <screen>   (the screens are listed in the case below and in .github/workflows/e2e.yml)
set -u
SCREEN="$1"
PKG=com.hijricalendar
APK=app/build/outputs/apk/debug/app-debug.apk
TEST_APK=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

# size in pixels, density in dpi (dp = px * 160 / dpi), font sizes, extra test arguments
case "$SCREEN" in
  tiny)           SIZE=640x1136;  DPI=320; FONTS="1.0 1.3 1.5"; EXTRA="" ;;                       # 320×568 dp, very small phone
  flip-cover)     SIZE=720x760;   DPI=320; FONTS="1.0 1.3";     EXTRA="-e widgets false" ;;       # 360×380 dp, flip phone cover screen
  small)          SIZE=1080x1920; DPI=480; FONTS="1.0 1.3 1.5"; EXTRA="" ;;                       # 360×640 dp, small phone
  fold-cover)     SIZE=903x2315;  DPI=420; FONTS="1.0 1.3 1.5"; EXTRA="" ;;                       # 344×882 dp, foldable folded (narrow)
  phone)          SIZE=1080x2340; DPI=440; FONTS="1.0 1.3 1.5"; EXTRA="-e designSizes true" ;;    # 393×851 dp, usual phone
  large)          SIZE=1290x2796; DPI=480; FONTS="1.0 1.3 1.5"; EXTRA="" ;;                       # 430×932 dp, large phone
  phone-land)     SIZE=2340x1080; DPI=440; FONTS="1.0 1.3";     EXTRA="" ;;                       # 851×393 dp, phone on its side
  fold-open)      SIZE=1811x2176; DPI=420; FONTS="1.0 1.3";     EXTRA="" ;;                       # 690×829 dp, foldable unfolded
  fold-open-land) SIZE=2176x1811; DPI=420; FONTS="1.0 1.3";     EXTRA="" ;;                       # 829×690 dp, unfolded on its side
  tablet)         SIZE=1600x2560; DPI=320; FONTS="1.0 1.3";     EXTRA="" ;;                       # 800×1280 dp, tablet
  tablet-land)    SIZE=2560x1600; DPI=320; FONTS="1.0 1.3";     EXTRA="" ;;                       # 1280×800 dp, tablet on its side
  tablet-large)   SIZE=2048x2732; DPI=320; FONTS="1.0 1.3";     EXTRA="" ;;                       # 1024×1366 dp, large tablet
  *) echo "unknown screen $SCREEN"; exit 2 ;;
esac

adb wait-for-device
# The home screen app is not needed (widgets are drawn by the test) and, on a slow emulator, its
# "isn't responding" dialog covered the app in the pictures. Turn it off, and hide error dialogs.
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1 || true
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
# Let the app turn freely; the size below decides portrait or landscape.
adb shell settings put system accelerometer_rotation 0
adb shell wm size "$SIZE"
adb shell wm density "$DPI"
sleep 3
adb install -r -g "$APK" || exit 1
adb install -r -g "$TEST_APK" || exit 1

STATUS=0
mkdir -p e2e-out
for FONT in $FONTS; do
  LABEL="$SCREEN-font$FONT"
  echo "::group::$LABEL"
  adb shell settings put system font_scale "$FONT"
  adb shell pm clear "$PKG" >/dev/null
  adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS 2>/dev/null || true
  adb shell input keyevent KEYCODE_WAKEUP
  adb shell wm dismiss-keyguard 2>/dev/null || true
  # shellcheck disable=SC2086
  timeout 1800 adb shell am instrument -w -r -e class "$PKG.E2eTour" -e label "$LABEL" $EXTRA \
      "$PKG.test/androidx.test.runner.AndroidJUnitRunner" > "e2e-out/$LABEL.log" 2>&1
  cat "e2e-out/$LABEL.log" | tail -40
  # The day card's title for every day of a year (DayHeaderCheck.kt), at this font size.
  # shellcheck disable=SC2086
  timeout 1200 adb shell am instrument -w -r -e class "$PKG.DayHeaderCheck" -e label "$LABEL" \
      "$PKG.test/androidx.test.runner.AndroidJUnitRunner" > "e2e-out/$LABEL-days.log" 2>&1
  cat "e2e-out/$LABEL-days.log" | tail -20
  mkdir -p "e2e-out/$LABEL"
  adb pull "/sdcard/Android/data/$PKG/files/e2e/$LABEL/." "e2e-out/$LABEL/" >/dev/null 2>&1 || true
  if ! grep -q "^OK (1 test)" "e2e-out/$LABEL.log"; then
    STATUS=1
    echo "::error title=E2E $LABEL::$(grep -m1 -A2 'problems,' "e2e-out/$LABEL.log" | tr '\n' ' ' | cut -c1-300)"
    [ -f "e2e-out/$LABEL/report.txt" ] || echo "no report: the test crashed or timed out" > "e2e-out/$LABEL/report.txt"
  fi
  if ! grep -q "^OK (1 test)" "e2e-out/$LABEL-days.log"; then
    STATUS=1
    echo "::error title=Every day $LABEL::$(grep -m1 -A2 'problems\.' "e2e-out/$LABEL-days.log" | tr '\n' ' ' | cut -c1-300)"
    mkdir -p "e2e-out/$LABEL/days"
    [ -f "e2e-out/$LABEL/days/report.txt" ] || echo "no report: the test crashed or timed out" > "e2e-out/$LABEL/days/report.txt"
  fi
  echo "::endgroup::"
done
adb shell settings put system font_scale 1.0
exit $STATUS
