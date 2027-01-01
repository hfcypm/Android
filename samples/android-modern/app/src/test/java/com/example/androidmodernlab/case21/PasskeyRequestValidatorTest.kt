package com.example.androidmodernlab.case21
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
class PasskeyRequestValidatorTest {
 @Test fun acceptsValidServerRequestWithoutMutation() {
  val json = """{"challenge":"server-value","rpId":"example.com"}"""
  assertEquals(json, PasskeyRequestValidator.validate(json))
 }
 @Test fun rejectsBlankInput() { assertNull(PasskeyRequestValidator.validate(" ")) }
 @Test fun rejectsMalformedJson() { assertNull(PasskeyRequestValidator.validate("not-json")) }
 @Test fun rejectsNonObjectJson() { assertNull(PasskeyRequestValidator.validate("""["x"]""")) }
 @Test fun rejectsMissingRequiredFields() {
  assertNull(PasskeyRequestValidator.validate("""{"rpId":"example.com"}"""))
  assertNull(PasskeyRequestValidator.validate("""{"challenge":"abc"}"""))
 }
}
