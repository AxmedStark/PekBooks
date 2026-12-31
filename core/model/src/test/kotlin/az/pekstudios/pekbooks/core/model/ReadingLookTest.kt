package az.pekstudios.pekbooks.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ReadingLookTest {

    @Test
    fun `text grows and shrinks in the same steps`() {
        assertThat(ReadingLook().larger().textSize).isEqualTo(110)
        assertThat(ReadingLook().larger().smaller()).isEqualTo(ReadingLook())
    }

    @Test
    fun `text never gets too large or too small to read`() {
        val largest = generateSequence(ReadingLook()) { it.larger() }.take(100).last()
        val smallest = generateSequence(ReadingLook()) { it.smaller() }.take(100).last()

        assertThat(largest.textSize).isEqualTo(250)
        assertThat(largest.canBeLarger).isFalse()
        assertThat(largest.canBeSmaller).isTrue()
        assertThat(smallest.textSize).isEqualTo(60)
        assertThat(smallest.canBeSmaller).isFalse()
        assertThat(smallest.canBeLarger).isTrue()
    }
}
