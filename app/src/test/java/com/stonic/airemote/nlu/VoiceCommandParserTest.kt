package com.stonic.airemote.nlu

import com.stonic.airemote.model.AssistantAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun parsesEnglishAndBengaliCalls() {
        assertEquals(AssistantAction.MakeCall("Mom"), VoiceCommandParser.parseLocal("call Mom"))
        assertEquals(AssistantAction.MakeCall("01711223344"), VoiceCommandParser.parseLocal("dial 01711223344"))
        assertEquals(AssistantAction.MakeCall("রহিম"), VoiceCommandParser.parseLocal("রহিমকে কল দাও"))
        assertEquals(AssistantAction.MakeCall("Rahim"), VoiceCommandParser.parseLocal("Rahim ke call dao"))
    }

    @Test
    fun parsesMusicCommandsInAllLanguages() {
        assertEquals(
            AssistantAction.PlayMusic("Arijit Singh"),
            VoiceCommandParser.parseLocal("play song Arijit Singh")
        )
        assertEquals(
            AssistantAction.PlayMusic("অরিজিৎ"),
            VoiceCommandParser.parseLocal("গান চালাও অরিজিৎ")
        )
        assertEquals(
            AssistantAction.PlayMusic("lofi"),
            VoiceCommandParser.parseLocal("gaan chalao lofi")
        )
    }

    @Test
    fun parsesSmsAndWhatsappMessages() {
        assertEquals(
            AssistantAction.SendWhatsApp("Rahim", "how are you"),
            VoiceCommandParser.parseLocal("send whatsapp to Rahim saying how are you")
        )
        assertEquals(
            AssistantAction.SendSms("Mom", "I am home"),
            VoiceCommandParser.parseLocal("message Mom, I am home")
        )
        assertEquals(
            AssistantAction.SendSms("রহিম", "আমি আসছি"),
            VoiceCommandParser.parseLocal("রহিমকে মেসেজ দাও আমি আসছি")
        )
    }

    @Test
    fun parsesTodoAndNotes() {
        assertEquals(
            AssistantAction.AddTodo("buy groceries"),
            VoiceCommandParser.parseLocal("add todo buy groceries")
        )
        assertEquals(
            AssistantAction.AddTodo("বাজার করা"),
            VoiceCommandParser.parseLocal("টুডু যোগ করো বাজার করা")
        )
        val note = VoiceCommandParser.parseLocal("take a note build stonic voice assistant")
        assertTrue(note is AssistantAction.AddNote)
        assertEquals("build stonic voice assistant", (note as AssistantAction.AddNote).content)
    }

    @Test
    fun parsesAppsAlarmsFlashlightAndPc() {
        assertEquals(AssistantAction.OpenApp("YouTube"), VoiceCommandParser.parseLocal("open YouTube"))
        assertEquals(AssistantAction.SetAlarm(6, 30), VoiceCommandParser.parseLocal("set alarm 6:30 am"))
        assertEquals(AssistantAction.SetTimer(300), VoiceCommandParser.parseLocal("set timer 5 minutes"))
        assertEquals(AssistantAction.ToggleFlashlight(true), VoiceCommandParser.parseLocal("turn on flashlight"))
        assertEquals(AssistantAction.PcCommand("lock"), VoiceCommandParser.parseLocal("pc lock"))
    }

    @Test
    fun returnsNullForOpenConversation() {
        assertNull(VoiceCommandParser.parseLocal("how is the weather feeling today?"))
    }
}
