package codes.gibber.phone.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NumbersTest {
    @Test
    fun aGroupIsKnownByItsPeopleWhateverOrderOrFormat() {
        assertEquals(Numbers.groupKey(listOf("5550100002", "+1 (555) 010-0001")), Numbers.groupKey(listOf("15550100001", "(555) 010-0002")))
        assertEquals("5550100001,5550100002", Numbers.groupKey(listOf("5550100002", "+1 (555) 010-0001")))
    }
}
