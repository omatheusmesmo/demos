"""A desktop that nobody sees: sway without a monitor. The windows under test never reach the desktop of the user."""
import os
import shutil
import subprocess
import tempfile
import time
from pathlib import Path

HERE = Path(__file__).parent
CREMA = (0xEC, 0xC5, 0x8A)


class Stage:
    def __enter__(self):
        self.folder = Path(tempfile.mkdtemp(prefix="stage-"))
        hidden = {"DISPLAY", "WAYLAND_DISPLAY", "SWAYSOCK", "HYPRLAND_INSTANCE_SIGNATURE"}
        self.env = {k: v for k, v in os.environ.items() if k not in hidden}
        self.env |= {"XDG_RUNTIME_DIR": str(self.folder), "WLR_BACKENDS": "headless", "WLR_LIBINPUT_NO_DEVICES": "1"}
        with open(self.folder / "log", "w") as log:
            self.sway = subprocess.Popen(["sway", "-c", HERE / "stage.conf"], env=self.env, stdout=log, stderr=log)
        names = self._wait(lambda: (self.folder / "display").exists() and (self.folder / "display").read_text().split())
        self.env |= {"DISPLAY": names[0], "WAYLAND_DISPLAY": names[1], "XDG_SESSION_TYPE": "wayland"}
        return self

    def __exit__(self, *_):
        self.sway.terminate()
        self.sway.wait(10)
        shutil.rmtree(self.folder)

    def _wait(self, ready, seconds=10):
        end = time.time() + seconds
        while time.time() < end:
            if value := ready():
                return value
            time.sleep(0.05)
        raise SystemExit("sway did not start:\n" + (self.folder / "log").read_text())

    def picture(self, file):
        subprocess.run(["grim", "-o", "HEADLESS-1", file], env=self.env, check=True)

    def button_is_visible(self):
        """Looks at one column of the screen, which crosses the main button near its left end."""
        shot = subprocess.run(["grim", "-g", "1000,0 1x800", "-t", "ppm", "-"], env=self.env, check=True, capture_output=True)
        pixels = shot.stdout[-800 * 3:]
        return any(all(abs(pixels[i + c] - CREMA[c]) < 12 for c in range(3)) for i in range(0, len(pixels), 3))
