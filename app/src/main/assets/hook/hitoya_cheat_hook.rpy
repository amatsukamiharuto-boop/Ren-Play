## ===========================================================================
## HiToYa Interactive - Ren'Play cheat hook (v1.0.0)
##
## Disuntikkan oleh Ren'Play ke SALINAN KERJA game (bukan ke folder asli) sebagai
## game/zz_hitoya_cheat_hook.rpy, dan dihapus lagi saat game ditutup.
## Kompatibel dengan Ren'Py 7.x (Python 2) dan 8.x (Python 3).
##
## Fungsi:
##   1. Memaksa direktori save ke game/saves (dari env RENPLAY_SAVEDIR).
##   2. Menjalankan server JSON-lines di Unix socket (env RENPLAY_SOCKET) untuk
##      menu cheat Kotlin: editor variabel, skip, unlock, jump label, petunjuk pilihan.
##   3. Semua perubahan state dijalankan di thread utama Ren'Py lewat
##      config.periodic_callbacks.
## ===========================================================================

## Snapshot nama store bawaan SEBELUM script game dijalankan, untuk membedakan
## variabel milik game dari variabel internal Ren'Py.
init -1999 python in hitoya_cheat:
    BASELINE = set(vars(renpy.store).keys())

init 1999 python in hitoya_cheat:
    import os
    import re
    import json
    import socket
    import threading

    SOCK_PATH = os.environ.get("RENPLAY_SOCKET")
    SAVE_DIR = os.environ.get("RENPLAY_SAVEDIR")
    CHEAT_ON = os.environ.get("RENPLAY_CHEAT", "1") != "0"
    try:
        FPS = int(os.environ.get("RENPLAY_FPS", "0") or 0)
    except ValueError:
        FPS = 0

    _INT = (int,)
    _STR = (str,)
    try:
        _INT = (int, long)
        _STR = (str, unicode)
    except NameError:
        pass

    _queue = []
    _lock = threading.Lock()
    _state = {"menu": [], "effects": None, "orig_skip_delay": None}

    ## ------------------------------------------------------------------ save dir
    if SAVE_DIR:
        try:
            if not os.path.isdir(SAVE_DIR):
                os.makedirs(SAVE_DIR)
            renpy.config.savedir = SAVE_DIR
            renpy.config.save_directory = None
        except Exception:
            pass

    ## ------------------------------------------------------------------ batas FPS (eksperimental)
    if FPS > 0:
        try:
            renpy.config.framerate = FPS
        except Exception:
            pass
        try:
            renpy.store.preferences.gl_framerate = FPS
        except Exception:
            pass

    ## ------------------------------------------------------------------ ikon game untuk pustaka
    ICON_OUT = os.environ.get("RENPLAY_ICON_OUT")

    def _export_icon():
        if not ICON_OUT:
            return
        try:
            if os.path.isfile(ICON_OUT) and os.path.getsize(ICON_OUT) > 0:
                return
            names = []
            wi = getattr(renpy.config, "window_icon", None)
            if wi:
                names.append(wi)
            names.extend(["gui/window_icon.png", "icon.png"])
            for n in names:
                try:
                    f = renpy.loader.load(n)
                    data = f.read()
                    f.close()
                except Exception:
                    continue
                if data and len(data) < 4000000:
                    d = os.path.dirname(ICON_OUT)
                    if d and not os.path.isdir(d):
                        os.makedirs(d)
                    with open(ICON_OUT, "wb") as out:
                        out.write(data)
                    return
        except Exception:
            pass

    _export_icon()

    ## ------------------------------------------------------------------ helpers
    def _type_of(v):
        if isinstance(v, bool):
            return "bool"
        if isinstance(v, _INT):
            return "int"
        if isinstance(v, float):
            return "float"
        if isinstance(v, _STR):
            return "str"
        return None

    def _parse(t, raw):
        if t == "bool":
            return str(raw).strip().lower() in ("1", "true", "yes", "on")
        if t == "int":
            return int(float(raw))
        if t == "float":
            return float(raw)
        return raw

    def _valid_name(name):
        return bool(re.match(r"^[A-Za-z][A-Za-z0-9_]*$", name))

    def _run_main(fn, timeout=3.0):
        """Jalankan fn di thread utama (via periodic callback) dan tunggu hasilnya."""
        ev = threading.Event()
        box = {}

        def job():
            try:
                box["r"] = fn()
            except Exception as e:
                box["e"] = str(e)
            ev.set()

        with _lock:
            _queue.append(job)
        ev.wait(timeout)
        if not ev.is_set():
            raise RuntimeError("Game is busy (no interaction running)")
        if "e" in box:
            raise RuntimeError(box["e"])
        return box.get("r")

    def _periodic():
        if _locks:
            _apply_locks()
        with _lock:
            jobs = list(_queue)
            del _queue[:]
        for i, job in enumerate(jobs):
            try:
                job()
            except BaseException:
                ## Jump menggunakan exception kontrol Ren'Py; kembalikan job sisa lalu teruskan.
                with _lock:
                    _queue[0:0] = jobs[i + 1:]
                raise

    ## ------------------------------------------------------------------ commands
    def _cmd_ping(a):
        return {"version": getattr(renpy, "version_only", "?")}

    ## ---- path variabel: name, obj.attr, list[0], dict['k'] -------------------------------
    _PATH_RE = re.compile(r"^[A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*|\[\d+\]|\['[^'\\]*'\])*$")
    _TOKEN_RE = re.compile(r"\.([A-Za-z_][A-Za-z0-9_]*)|\[(\d+)\]|\['([^'\\]*)'\]")

    def _step(obj, tok):
        if tok.group(1):
            return getattr(obj, tok.group(1))
        if tok.group(2) is not None:
            return obj[int(tok.group(2))]
        return obj[tok.group(3)]

    def _resolve(path):
        """Kembalikan (wadah, kunci, jenis) untuk path; jenis: 'attr' atau 'item'."""
        if not _PATH_RE.match(path):
            raise ValueError("Invalid path")
        base = re.match(r"^[A-Za-z_][A-Za-z0-9_]*", path).group(0)
        if base.startswith("_"):
            raise ValueError("Invalid path")
        rest = path[len(base):]
        if not rest:
            return (renpy.store, base, "attr")
        obj = getattr(renpy.store, base)
        toks = list(_TOKEN_RE.finditer(rest))
        for t in toks[:-1]:
            obj = _step(obj, t)
        last = toks[-1]
        if last.group(1):
            return (obj, last.group(1), "attr")
        if last.group(2) is not None:
            return (obj, int(last.group(2)), "item")
        return (obj, last.group(3), "item")

    def _get_path(path):
        cont, key, kind = _resolve(path)
        return getattr(cont, key) if kind == "attr" else cont[key]

    def _set_path(path, val):
        cont, key, kind = _resolve(path)
        if kind == "attr":
            setattr(cont, key, val)
        else:
            cont[key] = val

    def _is_user_object(o):
        mod = getattr(type(o), "__module__", "") or ""
        return mod == "store" or mod.startswith("store.")

    def _walk(prefix, obj, depth, out, seen):
        if len(out) >= 4000:
            return
        t = _type_of(obj)
        if t is not None:
            if t == "float" and (obj != obj or obj in (float("inf"), float("-inf"))):
                return
            out.append({"name": prefix, "type": t, "value": obj})
            return
        if depth >= 3:
            return
        oid = id(obj)
        if oid in seen:
            return
        if isinstance(obj, list):
            seen.add(oid)
            for i, v in enumerate(list(obj)[:80]):
                _walk("%s[%d]" % (prefix, i), v, depth + 1, out, seen)
        elif isinstance(obj, dict):
            seen.add(oid)
            for k in list(obj.keys())[:80]:
                if isinstance(k, _STR) and "'" not in k and "\\" not in k:
                    _walk("%s['%s']" % (prefix, k), obj[k], depth + 1, out, seen)
        elif _is_user_object(obj):
            seen.add(oid)
            d = getattr(obj, "__dict__", None)
            if d:
                for k in list(d.keys()):
                    if isinstance(k, _STR) and not k.startswith("_"):
                        _walk("%s.%s" % (prefix, k), d[k], depth + 1, out, seen)

    def _cmd_list_vars(a):
        out = []
        seen = set()
        for k, v in list(vars(renpy.store).items()):
            if k.startswith("_") or k in BASELINE:
                continue
            _walk(k, v, 0, out, seen)
        out.sort(key=lambda o: o["name"])
        return out

    def _cmd_set_var(a):
        path = a["name"]
        val = _parse(a.get("type"), a.get("value"))

        def apply():
            _set_path(path, val)
            renpy.restart_interaction()

        _run_main(apply)
        return {"name": path}

    ## ---- kunci nilai (variabel dijaga tetap) -----------------------------------------------
    _locks = {}

    def _apply_locks():
        for path, want in list(_locks.items()):
            try:
                if _get_path(path) != want:
                    _set_path(path, want)
            except Exception:
                pass

    def _cmd_lock_var(a):
        path = a["name"]
        if a.get("on"):
            val = _parse(a.get("type"), a.get("value"))

            def apply():
                _set_path(path, val)
                _locks[path] = val

            _run_main(apply)
        else:
            _locks.pop(path, None)
        return {"name": path}

    def _cmd_list_locks(a):
        return sorted(_locks.keys())

    ## ---- skip dengan menahan jari --------------------------------------------------------------
    def _cmd_skip_hold(a):
        on = bool(a.get("on"))
        unseen = bool(a.get("unseen", True))

        def apply():
            prefs = renpy.store.preferences
            if on:
                if "orig_unseen" not in _state:
                    _state["orig_unseen"] = prefs.skip_unseen
                if unseen:
                    prefs.skip_unseen = True
                renpy.config.allow_skipping = True
                renpy.config.fast_skipping = True
                renpy.store._skipping = True
                renpy.config.skipping = "fast"
            else:
                renpy.config.skipping = None
                if "orig_unseen" in _state:
                    prefs.skip_unseen = _state.pop("orig_unseen")
            renpy.restart_interaction()

        _run_main(apply, timeout=2.0)
        return {"on": on}

    ## ---- preferensi game ---------------------------------------------------------------------------
    def _cmd_get_prefs(a):
        p = renpy.store.preferences
        return {
            "text_cps": int(getattr(p, "text_cps", 0) or 0),
            "afm_time": float(getattr(p, "afm_time", 15) or 0),
            "afm_enable": bool(getattr(p, "afm_enable", False)),
            "transitions": int(getattr(p, "transitions", 2)),
            "rollback": bool(renpy.config.rollback_enabled),
        }

    def _cmd_set_prefs(a):
        def apply():
            p = renpy.store.preferences
            if "text_cps" in a:
                p.text_cps = int(a["text_cps"])
            if "afm_time" in a:
                p.afm_time = float(a["afm_time"])
            if "afm_enable" in a:
                p.afm_enable = bool(a["afm_enable"])
            if "transitions" in a:
                p.transitions = int(a["transitions"])
            if "rollback" in a:
                renpy.config.rollback_enabled = bool(a["rollback"])
            renpy.restart_interaction()

        _run_main(apply)
        return {}

    ## ---- konsol Python -------------------------------------------------------------------------------
    def _cmd_run_code(a):
        code = a.get("code") or ""

        def apply():
            g = renpy.store.__dict__
            try:
                try:
                    r = eval(compile(code, "<console>", "eval"), g)
                    out = repr(r)
                except SyntaxError:
                    exec(compile(code, "<console>", "exec"), g)
                    out = ""
                renpy.restart_interaction()
                return {"ok": True, "out": out[:2000]}
            except Exception as e:
                return {"ok": False, "out": ("%s: %s" % (type(e).__name__, e))[:2000]}

        return _run_main(apply, timeout=8.0)

    def _persistent_items():
        p = renpy.game.persistent
        out = []
        for k, v in list(vars(p).items()):
            if k.startswith("_"):
                continue
            t = _type_of(v)
            if t is not None:
                out.append({"name": k, "type": t, "value": v})
        out.sort(key=lambda o: o["name"])
        return out

    def _cmd_list_persistent(a):
        return _persistent_items()

    def _cmd_set_persistent(a):
        name = str(a["name"])
        if not _valid_name(name):
            raise ValueError("Invalid name")
        val = _parse(a.get("type"), a.get("value"))

        def apply():
            setattr(renpy.game.persistent, name, val)
            renpy.save_persistent()

        _run_main(apply)
        return {"name": name}

    def _game_labels():
        out = []
        for k, n in list(renpy.game.script.namemap.items()):
            if not isinstance(k, _STR):
                continue
            if not isinstance(n, renpy.ast.Label):
                continue
            if k.startswith("_") or "." in k:
                continue
            fn = getattr(n, "filename", "") or ""
            if fn.startswith("renpy/") or fn.startswith("renpy\\"):
                continue
            out.append((k, fn, getattr(n, "linenumber", 0)))
        out.sort(key=lambda t: (t[1], t[2]))
        return out

    def _cmd_list_labels(a):
        return [{"name": k, "file": f, "line": l} for (k, f, l) in _game_labels()]

    def _cmd_jump(a):
        label = str(a["label"])
        if not renpy.has_label(label):
            raise ValueError("Unknown label")

        def job():
            ## Tidak dibungkus try/except: jump bekerja lewat exception kontrol Ren'Py.
            if renpy.context_nesting_level() > 0:
                renpy.jump_out_of_context(label)
            else:
                renpy.jump(label)

        with _lock:
            _queue.append(job)
        return {"queued": True}

    def _cmd_set_skip(a):
        turbo = bool(a.get("turbo"))
        unseen = bool(a.get("unseen"))
        after = bool(a.get("after_choices"))

        def apply():
            if _state["orig_skip_delay"] is None:
                _state["orig_skip_delay"] = renpy.config.skip_delay
            renpy.store.preferences.skip_unseen = unseen
            renpy.store.preferences.skip_after_choices = after
            renpy.config.allow_skipping = True
            renpy.config.fast_skipping = True
            renpy.config.skip_delay = 3 if turbo else _state["orig_skip_delay"]
            renpy.config.skipping = "fast" if turbo else None
            renpy.store._skipping = True
            renpy.restart_interaction()

        _run_main(apply)
        return {"turbo": turbo}

    _AUDIO_EXT = (".ogg", ".mp3", ".wav", ".opus", ".flac", ".mp2")

    def _cmd_unlock_all(a):
        enable_flags = bool(a.get("flags"))
        counts = {"images": 0, "audio": 0, "labels": 0, "flags": 0}

        def apply():
            p = renpy.game.persistent
            if getattr(p, "_seen_images", None) is None:
                p._seen_images = {}
            if getattr(p, "_seen_audio", None) is None:
                p._seen_audio = {}
            if getattr(p, "_seen_ever", None) is None:
                p._seen_ever = {}
            for name in list(renpy.display.image.images.keys()):
                p._seen_images[name] = True
                counts["images"] += 1
            try:
                for fn in renpy.list_files():
                    if fn.lower().endswith(_AUDIO_EXT):
                        p._seen_audio[fn] = True
                        counts["audio"] += 1
            except Exception:
                pass
            for (k, f, l) in _game_labels():
                p._seen_ever[k] = True
                counts["labels"] += 1
            if enable_flags:
                for item in _persistent_items():
                    if item["type"] == "bool" and not item["value"]:
                        setattr(p, item["name"], True)
                        counts["flags"] += 1
            renpy.save_persistent()
            renpy.restart_interaction()

        _run_main(apply, timeout=8.0)
        return counts

    ## --- Choice highlighter -----------------------------------------------------------
    _ASSIGN = re.compile(r"^\s*([A-Za-z_][A-Za-z0-9_\.]*)\s*(\+=|-=|\*=|=)\s*(.+?)\s*$")
    _TAGS = re.compile(r"\{[^}]*\}")

    def _norm(s):
        return _TAGS.sub("", s or "").strip()

    def _scan_effects():
        """Analisis statis semua node Menu: pilihan mana yang mengubah variabel."""
        eff = {}
        for k, n in list(renpy.game.script.namemap.items()):
            if not isinstance(n, renpy.ast.Menu):
                continue
            for item in n.items:
                label, block = item[0], item[2]
                if not block or label is None:
                    continue
                fx = []
                for stmt in block:
                    if not isinstance(stmt, renpy.ast.Python):
                        continue
                    try:
                        src = stmt.code.source
                    except Exception:
                        continue
                    for line in src.splitlines():
                        m = _ASSIGN.match(line)
                        if not m:
                            continue
                        var, op, rhs = m.group(1), m.group(2), m.group(3)
                        if var.startswith("_"):
                            continue
                        if op == "+=":
                            fx.append("%s +%s" % (var, rhs))
                        elif op == "-=":
                            fx.append("%s -%s" % (var, rhs))
                        elif op == "*=":
                            fx.append("%s x%s" % (var, rhs))
                        else:
                            fx.append("%s = %s" % (var, rhs))
                if fx:
                    eff[_norm(label)] = fx
        return eff

    def _effects():
        if _state["effects"] is None:
            try:
                _state["effects"] = _scan_effects()
            except Exception:
                _state["effects"] = {}
        return _state["effects"]

    def _cmd_current_menu(a):
        eff = _effects()
        return [{"caption": c, "effects": eff.get(_norm(c), [])} for c in list(_state["menu"])]

    ## Rekam item menu yang sedang tampil (tanpa mengubah labelnya).
    try:
        _orig_menu = getattr(renpy.store, "menu", None) if CHEAT_ON else None
        if _orig_menu is not None and not getattr(_orig_menu, "_hitoya_wrapped", False):
            def _menu_wrapper(items, *args, **kwargs):
                try:
                    _state["menu"] = [it[0] for it in items if it[0]]
                except Exception:
                    _state["menu"] = []
                try:
                    return _orig_menu(items, *args, **kwargs)
                finally:
                    _state["menu"] = []
            _menu_wrapper._hitoya_wrapped = True
            renpy.store.menu = _menu_wrapper
    except Exception:
        pass

    ## ------------------------------------------------------------------ IPC server
    _COMMANDS = {
        "ping": _cmd_ping,
        "list_vars": _cmd_list_vars,
        "set_var": _cmd_set_var,
        "lock_var": _cmd_lock_var,
        "list_locks": _cmd_list_locks,
        "skip_hold": _cmd_skip_hold,
        "get_prefs": _cmd_get_prefs,
        "set_prefs": _cmd_set_prefs,
        "run_code": _cmd_run_code,
        "list_persistent": _cmd_list_persistent,
        "set_persistent": _cmd_set_persistent,
        "list_labels": _cmd_list_labels,
        "jump": _cmd_jump,
        "set_skip": _cmd_set_skip,
        "unlock_all": _cmd_unlock_all,
        "current_menu": _cmd_current_menu,
    }

    def _handle(req):
        fn = _COMMANDS.get(req.get("cmd"))
        if fn is None:
            return {"ok": False, "error": "Unknown command"}
        try:
            return {"ok": True, "data": fn(req.get("args") or {})}
        except Exception as e:
            return {"ok": False, "error": str(e)}

    def _client(conn):
        f = conn.makefile("rb")
        try:
            for line in iter(f.readline, b""):
                line = line.strip()
                if not line:
                    continue
                try:
                    resp = _handle(json.loads(line.decode("utf-8")))
                except Exception as e:
                    resp = {"ok": False, "error": str(e)}
                conn.sendall((json.dumps(resp) + "\n").encode("utf-8"))
        except Exception:
            pass
        finally:
            try:
                conn.close()
            except Exception:
                pass

    def _serve():
        try:
            try:
                os.unlink(SOCK_PATH)
            except OSError:
                pass
            srv = socket.socket(socket.AF_UNIX, socket.SOCK_STREAM)
            srv.bind(SOCK_PATH)
            srv.listen(2)
            while True:
                conn, addr = srv.accept()
                t = threading.Thread(target=_client, args=(conn,))
                t.daemon = True
                t.start()
        except Exception:
            pass

    renpy.config.periodic_callbacks.append(_periodic)

    if SOCK_PATH and not renpy.session.get("hitoya_cheat_started"):
        renpy.session["hitoya_cheat_started"] = True
        _srv_thread = threading.Thread(target=_serve)
        _srv_thread.daemon = True
        _srv_thread.start()
