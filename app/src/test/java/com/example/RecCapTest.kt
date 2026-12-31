package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.locale.LocaleHelper
import com.example.model.AppLanguage
import com.example.model.PrivilegedBackend
import com.example.model.RecCapConfig
import com.example.model.VideoCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecCapTest {

  @Test
  fun `app name and all 12 languages are configured`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Rec. Cap - Gravador de Tela", context.getString(R.string.app_name))
    assertEquals(13, AppLanguage.entries.size) // System + 12 languages
  }

  @Test
  fun `privileged backend default is Shizuku followed by Dhizuku and Root`() {
    val config = RecCapConfig()
    assertEquals(PrivilegedBackend.SHIZUKU, config.privilegedBackend)
    assertTrue(PrivilegedBackend.SHIZUKU.orderIndex < PrivilegedBackend.DHIZUKU.orderIndex)
    assertTrue(PrivilegedBackend.DHIZUKU.orderIndex < PrivilegedBackend.ROOT.orderIndex)
  }

  @Test
  fun `bitrate calculation respects manual and auto modes`() {
    val manual = RecCapConfig(autoBitrate = false, manualBitrateMbps = 25)
    assertEquals(25_000_000, manual.resolvedVideoBitrateBps(1080, 1920))

    val autoAvc = RecCapConfig(autoBitrate = true, videoCodec = VideoCodec.AVC, fps = 60)
    val autoHevc = RecCapConfig(autoBitrate = true, videoCodec = VideoCodec.HEVC, fps = 60)
    assertTrue(autoHevc.resolvedVideoBitrateBps(1080, 1920) < autoAvc.resolvedVideoBitrateBps(1080, 1920))
  }

  @Test
  fun `locale helper persists selected language tag`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    LocaleHelper.saveAndApplyLanguage(context, AppLanguage.PORTUGUESE_BR)
    assertEquals("pt-BR", LocaleHelper.getSavedLanguageTag(context))
  }
}
