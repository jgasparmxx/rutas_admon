import re

files = [
    r"c:\GASPAR\baches\rutas_admon\composeApp\src\androidMain\kotlin\com\gaspar\rutas\admon\sync\SyncManager.kt",
    r"c:\GASPAR\baches\rutas_admon\composeApp\src\desktopMain\kotlin\com\gaspar\rutas\admon\sync\SyncManager.kt"
]

for filepath in files:
    with open(filepath, "r", encoding="utf-8") as f:
        content = f.read()

    # Remove all added EventoEntity methods
    content = re.sub(r"\s*private fun EventoEntity\.toJson.*?jsonToEventoEntity\(obj: JSONObject\): EventoEntity \{.*?\n    \}\n", "", content, flags=re.DOTALL)
    content = re.sub(r"\s*private suspend fun syncEventos.*?// 2\. Descargar actualizaciones remotas.*?\n    \}\n", "", content, flags=re.DOTALL)
    content = re.sub(r"\s*actual suspend fun uploadEvento.*?deleteEventoOnServer.*?Result\.failure\(e\)\n        \}\n    \}\n", "", content, flags=re.DOTALL)
    content = re.sub(r"onProgress\(\"Sincronizando Eventos\.\.\.\"\)\s+syncEventos\(db, localMax\)", "", content)

    with open(filepath, "w", encoding="utf-8") as f:
        f.write(content)
print("Done")
