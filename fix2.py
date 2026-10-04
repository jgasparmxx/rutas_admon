import re

files = [
    r"c:\GASPAR\baches\rutas_admon\composeApp\src\androidMain\kotlin\com\gaspar\rutas\admon\sync\SyncManager.kt",
    r"c:\GASPAR\baches\rutas_admon\composeApp\src\desktopMain\kotlin\com\gaspar\rutas\admon\sync\SyncManager.kt"
]

for filepath in files:
    with open(filepath, "r", encoding="utf-8") as f:
        content = f.read()

    # Find the second occurrence of EventoEntity.toJson
    idx1 = content.find("fun EventoEntity.toJson")
    idx2 = content.find("fun EventoEntity.toJson", idx1 + 1)
    
    if idx2 != -1:
        # It means there's a duplicate json serialization block for EventoEntity. 
        # I want to remove the block that starts with my injection.
        # My injection was     private fun EventoEntity.toJson and ends right before     private fun jsonToParticipanteEntity or something.
        # Let's just use regex to remove the second block.
        # Actually my injection was placed BEFORE jsonToParticipanteEntity. So the first occurrence might be the user's, and the second is mine?
        # Let's just remove the block containing my exact injected string.
        injected = r"\s*private fun EventoEntity\.toJson\(includeId: Boolean = false\): JSONObject \{\s*return JSONObject\(\)\.apply \{\s*if \(includeId && idInvitacion > 0\) put\(\"id_invitacion\", idInvitacion\).*?jsonToEventoEntity\(obj: JSONObject\): EventoEntity \{.*?fupdate = parseIsoOrMillisToMillis\(obj\.opt\(\"fupdate\"\)\) \?: 0L\s*\)\s*\}"
        
        content = re.sub(injected, "", content, flags=re.DOTALL)
        
    # Also I injected uploadEvento TWICE. Let's find out if there's duplicate uploadEvento.
    idx_up1 = content.find("actual suspend fun uploadEvento")
    idx_up2 = content.find("actual suspend fun uploadEvento", idx_up1 + 1)
    if idx_up2 != -1:
        injected_up = r"\s*actual suspend fun uploadEvento\(evento: EventoEntity\): Result<Unit> = withContext\(Dispatchers\.IO\) \{.*?actual suspend fun deleteEventoOnServer.*?Result\.failure\(e\)\s*\}\s*\}"
        # We want to replace all occurrences with a single one.
        match = re.search(injected_up, content, flags=re.DOTALL)
        if match:
            # Remove all
            content = re.sub(injected_up, "", content, flags=re.DOTALL)
            # Add one back
            content = content + "\n" + match.group(0)

    # I also injected syncEventos TWICE?
    idx_sync1 = content.find("private suspend fun syncEventos")
    idx_sync2 = content.find("private suspend fun syncEventos", idx_sync1 + 1)
    if idx_sync2 != -1:
        injected_sync = r"\s*private suspend fun syncEventos\(db: RutasAdmonDatabase, localMax: Long = 0L\) \{.*?\s*dao\.insertEvento\(remote\)\s*\}\s*\}"
        match_sync = re.search(injected_sync, content, flags=re.DOTALL)
        if match_sync:
            content = re.sub(injected_sync, "", content, flags=re.DOTALL)
            content = content + "\n" + match_sync.group(0)
            
    with open(filepath, "w", encoding="utf-8") as f:
        f.write(content)
print("Done fixing duplicates")
