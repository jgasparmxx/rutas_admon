package com.gaspar.rutas.admon.util

data class CostConcept(
    val desc: String,
    val costo: Double
)

object CostBreakdownHelper {
    fun parseJson(json: String?): List<CostConcept> {
        if (json.isNullOrBlank()) return emptyList()
        val list = mutableListOf<CostConcept>()
        try {
            val content = json.substringAfter("[").substringBeforeLast("]")
            if (content.isBlank()) return emptyList()
            
            // Split by "},{" to isolate objects
            val objStrings = content.split("},{")
            for (obj in objStrings) {
                // Remove trailing/leading braces
                val cleanObj = obj.replace("{", "").replace("}", "")
                
                var desc = ""
                var costo = 0.0
                
                // Split by key-value pairs (basic regex to not split inside quotes if possible)
                val parts = cleanObj.split("\",\"")
                for (p in parts) {
                    val kv = p.split("\":")
                    if (kv.size == 2) {
                        val key = kv[0].replace("\"", "").trim()
                        val valueStr = kv[1].replace("\"", "").trim()
                        if (key == "desc") {
                            desc = valueStr
                        } else if (key == "costo") {
                            costo = valueStr.toDoubleOrNull() ?: 0.0
                        }
                    }
                }
                
                if (desc.isNotEmpty() || costo > 0) {
                    list.add(CostConcept(desc, costo))
                }
            }
        } catch (e: Exception) {
            // Silently fail or log
        }
        return list
    }

    fun buildJson(concepts: List<CostConcept>): String {
        if (concepts.isEmpty()) return ""
        return "[" + concepts.joinToString(",") { 
            "{\"desc\":\"${it.desc.replace("\"", "\\\"")}\",\"costo\":${it.costo}}" 
        } + "]"
    }
}
