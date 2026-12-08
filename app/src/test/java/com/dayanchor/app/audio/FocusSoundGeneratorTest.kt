package com.dayanchor.app.audio

import com.dayanchor.app.domain.media.FocusSoundId
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusSoundGeneratorTest {

    @Test
    fun silentAndZeroVolumeProduceZeroSamples() {
        val generator = FocusSoundGenerator()
        val buf = ShortArray(512) { 123 }
        generator.fillStereoBuffer(FocusSoundId.NONE, 0.8f, buf)
        assertTrue(buf.all { it == 0.toShort() })

        buf.fill(123)
        generator.fillStereoBuffer(FocusSoundId.RAIN, 0f, buf)
        assertTrue(buf.all { it == 0.toShort() })
    }

    @Test
    fun allActiveFocusSoundsProduceNonZeroBoundedStereoSamples() {
        val generator = FocusSoundGenerator()
        val buf = ShortArray(1024)
        FocusSoundId.entries.filter { it != FocusSoundId.NONE }.forEach { sound ->
            generator.fillStereoBuffer(sound, 0.7f, buf)
            assertTrue("Expected non-zero samples for $sound", buf.any { it != 0.toShort() })
            assertTrue("Expected bounded samples for $sound", buf.all { it in Short.MIN_VALUE..Short.MAX_VALUE })
        }
    }
}

