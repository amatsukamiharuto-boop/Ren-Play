# Protokol IPC hook <-> UI cheat

Transport: Unix domain socket (path dari env `RENPLAY_SOCKET`). Satu baris JSON (UTF-8) per pesan.

Request:  `{"cmd": "<nama>", "args": { ... }}`
Response: `{"ok": true, "data": ...}` atau `{"ok": false, "error": "pesan"}`

| cmd | args | data |
|---|---|---|
| `ping` | – | `{version}` |
| `list_vars` | `filter` | `[{name,type,value}]` (type: bool/int/float/str) |
| `set_var` | `name,type,value` | `{name}` |
| `list_persistent` | – | `[{name,type,value}]` |
| `set_persistent` | `name,type,value` | `{name}` |
| `list_labels` | – | `[{name,file,line}]` |
| `jump` | `label` | `{queued:true}` |
| `set_skip` | `turbo,unseen,after_choices` | `{turbo}` |
| `unlock_all` | `flags` (bool) | `{images,audio,labels,flags}` |
| `current_menu` | – | `[{caption,effects:[...]}]` |

Perubahan state dijalankan di thread utama Ren'Py lewat `config.periodic_callbacks`; jika tidak ada interaksi
berjalan, perintah berakhir dengan error "Game is busy".
