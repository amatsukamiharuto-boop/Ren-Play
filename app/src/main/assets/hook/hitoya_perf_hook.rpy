init 1998 python in hitoya_perf:
    import os
    import gc

    try:
        LEVEL = int(os.environ.get("RENPLAY_PERF", "0") or 0)
    except ValueError:
        LEVEL = 0

    def _set(name, value):
        try:
            if hasattr(renpy.config, name):
                setattr(renpy.config, name, value)
        except Exception:
            pass

    def _raise(name, value):
        try:
            cur = getattr(renpy.config, name, None)
            if cur is None or cur < value:
                setattr(renpy.config, name, value)
        except Exception:
            pass

    def _prefs():
        try:
            p = renpy.store.preferences
            if LEVEL >= 2:
                p.gl_powersave = False
        except Exception:
            pass

    def _freeze():
        try:
            gc.collect()
            if hasattr(gc, "freeze"):
                gc.freeze()
        except Exception:
            pass
        _prefs()

    if LEVEL > 0:
        _set("developer", False)
        _set("debug", False)
        _set("profile", False)

        _raise("predict_statements", 96 if LEVEL >= 2 else 64)

        thr = (60000, 20, 20) if LEVEL >= 2 else (30000, 10, 10)
        _set("gc_thresholds", thr)
        try:
            gc.set_threshold(*thr)
        except Exception:
            pass

        if LEVEL >= 2:
            _set("mipmap", False)

        _prefs()

        try:
            if hasattr(renpy.config, "start_callbacks"):
                renpy.config.start_callbacks.append(_freeze)
            if hasattr(renpy.config, "after_load_callbacks"):
                renpy.config.after_load_callbacks.append(_freeze)
        except Exception:
            pass
