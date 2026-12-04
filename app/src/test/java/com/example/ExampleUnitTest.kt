package com.example

import com.example.data.GitHubUpdater
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun selectVariantApkAsset_picksMatchingApkForEachVariant() {
    val assets = listOf(
      Triple("Focus-Lock-Standard.apk", "https://example.com/std.apk", 10L),
      Triple("Focus-Lock-Notification-Blocker.apk", "https://example.com/notif.apk", 11L)
    )
    assertEquals(
      "Focus-Lock-Standard.apk",
      GitHubUpdater.selectVariantApkAsset(assets, enableNotificationBlocker = false)?.first
    )
    assertEquals(
      "Focus-Lock-Notification-Blocker.apk",
      GitHubUpdater.selectVariantApkAsset(assets, enableNotificationBlocker = true)?.first
    )
  }
}
