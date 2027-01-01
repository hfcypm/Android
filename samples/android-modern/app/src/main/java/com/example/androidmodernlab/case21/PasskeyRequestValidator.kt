package com.example.androidmodernlab.case21
import com.google.gson.JsonParser
import com.google.gson.JsonParseException
/** Shape validation only. RP server must verify challenge, origin, RP ID hash and signature. */
object PasskeyRequestValidator {
 fun validate(requestJson: String): String? {
  val raw = requestJson.trim()
  if (raw.isEmpty()) return null
  return try {
   val root = JsonParser.parseString(raw)
   if (!root.isJsonObject) return null
   val obj = root.asJsonObject
   val challenge = obj.get("challenge")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
   val rpId = obj.get("rpId")?.takeIf { it.isJsonPrimitive }?.asString
   if (challenge.isNullOrBlank() || rpId.isNullOrBlank()) null else raw
  } catch (_: JsonParseException) { null }
    catch (_: IllegalStateException) { null }
 }
}
