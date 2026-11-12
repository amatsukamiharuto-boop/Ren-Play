# Dijalankan oleh librenpy_runtime{7,8}.so setelah interpreter Python siap.
# Kompatibel Python 2 dan 3. Belum diuji pada Ren'Py asli; periksa terhadap versi Ren'Py Anda.
import os
import sys

runtime = os.environ["RENPLAY_RUNTIME_DIR"]
game_root = os.environ["RENPLAY_GAMEDIR"]          # berisi game/
engine = os.path.join(runtime, "renpy-engine")      # berisi paket 'renpy' dan 'pygame_sdl2' dst.

sys.path.insert(0, engine)
sys.argv = ["renpy", game_root]
os.chdir(game_root)

# Ren'Py ingin mengetahui ia berjalan di Android supaya memakai SDL & path yang tepat.
os.environ.setdefault("ANDROID_PUBLIC", game_root)
os.environ.setdefault("ANDROID_PRIVATE", game_root)

import renpy.bootstrap  # noqa: E402
renpy.bootstrap.bootstrap(renpy_base=engine)
