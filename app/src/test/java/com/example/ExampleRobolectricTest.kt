package com.example

import com.example.model.EmotionType
import com.example.model.MoodCategory
import com.example.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

  @Test
  fun `fer plus labels map accurately to mood categories and primary buckets`() {
    assertEquals(MoodCategory.HAPPY, MoodCategory.getMoodFromEmotion("happy"))
    assertEquals(MoodCategory.NATURAL, MoodCategory.getMoodFromEmotion("neutral"))
    assertEquals(MoodCategory.ANGRY, MoodCategory.getMoodFromEmotion("anger"))
    assertEquals(MoodCategory.SURPRISED, MoodCategory.getMoodFromEmotion("surprised"))
    assertEquals(MoodCategory.FEAR, MoodCategory.getMoodFromEmotion("fear"))
    assertEquals(MoodCategory.DISGUST, MoodCategory.getMoodFromEmotion("disgust"))
    assertEquals(MoodCategory.CONTEMPT, MoodCategory.getMoodFromEmotion("contempt"))

    assertEquals(MoodCategory.HAPPY, MoodCategory.toPrimaryBucket(MoodCategory.SURPRISED))
    assertEquals(MoodCategory.SAD, MoodCategory.toPrimaryBucket(MoodCategory.FEAR))
    assertEquals(MoodCategory.ANGRY, MoodCategory.toPrimaryBucket(MoodCategory.DISGUST))
    assertEquals(MoodCategory.ANGRY, MoodCategory.toPrimaryBucket(MoodCategory.CONTEMPT))
    assertEquals(EmotionType.HAPPY, EmotionType.fromMoodCategory(MoodCategory.SURPRISED))
  }

  @Test
  fun `song formats duration and normalizes mood`() {
    val song = Song("Track", "Artist", "anger", "content://audio/1", 195_000L, true)
    assertEquals("3:15", song.formattedDuration)
    assertEquals(MoodCategory.ANGRY, song.mood)
    assertTrue(song.isFavorite)
  }
}
