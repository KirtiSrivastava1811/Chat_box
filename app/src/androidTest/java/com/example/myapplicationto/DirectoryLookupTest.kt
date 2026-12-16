package com.example.myapplicationto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DirectoryLookupTest {
    @Test fun registeredContact() {
        assertEquals("peer", directoryUid("""[{"found":{"fields":{"uid":{"stringValue":"peer"}}}}]"""))
    }

    @Test fun missingContact() {
        assertNull(directoryUid("""[{"missing":"projects/example/databases/chatbox/documents/directory/example"}]"""))
    }

    @Test(expected = org.json.JSONException::class)
    fun incompleteResponseIsNotAnInvitation() {
        directoryUid("""[{"found":{}}]""")
    }
}
