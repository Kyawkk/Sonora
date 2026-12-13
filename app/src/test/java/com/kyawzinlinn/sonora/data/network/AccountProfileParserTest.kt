package com.kyawzinlinn.sonora.data.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountProfileParserTest {
    @Test
    fun `account menu answer gives name, handle and picture`() {
        val root = Json.parseToJsonElement(
            """{"actions":[{"openPopupAction":{"popup":{"multiPageMenuRenderer":{"header":{"activeAccountHeaderRenderer":{
                 "accountName":{"runs":[{"text":"Some Person"}]},
                 "channelHandle":{"runs":[{"text":"@someperson"}]},
                 "accountPhoto":{"thumbnails":[{"url":"//img/small"},{"url":"//img/big"}]}}}}}}}]}""",
        ).jsonObject
        val profile = InnerTubeParser.parseAccountProfile(root)!!
        assertEquals("Some Person", profile.name)
        assertEquals("@someperson", profile.handle)
        assertEquals("https://img/big", profile.avatarUrl)
    }

    @Test
    fun `answer without an account header gives null`() {
        assertNull(InnerTubeParser.parseAccountProfile(Json.parseToJsonElement("""{"a":1}""").jsonObject))
    }
}
