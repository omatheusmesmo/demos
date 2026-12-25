#!/usr/bin/env bash
# Opens the window that shows the standard components of one toolkit.
set -euo pipefail
cd "$(dirname "$0")/.."

package=dev.omatheusmesmo.demo.desktop
case "${1:-}" in
  swing) class=$package.swing.SwingPreferences ;;
  javafx) class=$package.javafx.JavaFxPreferences ;;
  swt) class=$package.swt.SwtPreferences ;;
  gtk) class=$package.gtk.GtkPreferences ;;
  qt) class=$package.qt.QtPreferences ;;
  imgui) class=$package.imgui.ImGuiPreferences ;;
  compose) class=$package.compose.ComposePreferencesKt ;;
  *) echo "usage: preferences.sh <swing|javafx|swt|gtk|qt|imgui|compose>"; exit 2 ;;
esac
exec "${JAVA_HOME:+$JAVA_HOME/bin/}java" --enable-native-access=ALL-UNNAMED \
  -cp "labs/$1/target/app.jar:labs/$1/target/lib/*" "$class" "${@:2}"
