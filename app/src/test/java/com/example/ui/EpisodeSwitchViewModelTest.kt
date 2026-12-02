package com.example.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.EpisodeEntity
import com.example.data.PodcastDao
import com.example.data.PodcastDatabase
import com.example.data.resetPodcastDatabaseSingleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EpisodeSwitchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var dao: PodcastDao
    private lateinit var viewModel: PodcastViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        resetPodcastDatabaseSingleton()
        val app = ApplicationProvider.getApplicationContext<Application>()
        dao = PodcastDatabase.getDatabase(app).podcastDao()
        viewModel = PodcastViewModel(app)
        viewModel.setOfflineMode(true)
    }

    @After
    fun tearDown() {
        resetPodcastDatabaseSingleton()
        Dispatchers.resetMain()
    }

    @Test
    fun nextPopsUpNextQueueFirst() = runTest {
        val a = episode("ep-a", publishTimestamp = 300L)
        val b = episode("ep-b", publishTimestamp = 200L)
        dao.insertEpisodes(listOf(a, b))
        setCurrentEpisode(a)
        viewModel.addEpisodeToQueueNext(b)

        viewModel.playNextEpisode()
        awaitCurrent("ep-b")

        assertEquals(emptyList<EpisodeEntity>(), viewModel.upNextQueue.value)
    }

    @Test
    fun previousWithoutOlderEpisodeReportsStatus() = runTest {
        val oldest = episode("ep-oldest", publishTimestamp = 100L)
        setCurrentEpisode(oldest)

        viewModel.playPreviousEpisode()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("ep-oldest", viewModel.currentPlayingEpisode.value?.id)
        assertEquals("Keine vorherige Folge gefunden.", viewModel.playerStatusMessage.value)
    }

    @Test
    fun nextWithoutAnyEpisodeReportsStatus() = runTest {
        val current = episode("ep-current", publishTimestamp = 100L)
        setCurrentEpisode(current)

        viewModel.playNextEpisode()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("ep-current", viewModel.currentPlayingEpisode.value?.id)
        assertEquals("Keine weitere Folge gefunden.", viewModel.playerStatusMessage.value)
    }

    @Test
    fun rapidDoubleNextConsumesOnlyOneQueueEntry() = runTest {
        val a = episode("ep-a", publishTimestamp = 300L)
        val b = episode("ep-b", publishTimestamp = 200L)
        val c = episode("ep-c", publishTimestamp = 100L)
        dao.insertEpisodes(listOf(a, b, c))
        setCurrentEpisode(a)
        viewModel.addEpisodeToQueueNext(b)
        viewModel.addEpisodeToQueueNext(c)

        viewModel.playNextEpisode()
        viewModel.playNextEpisode()

        awaitCurrent("ep-c")
        assertEquals(listOf("ep-b"), viewModel.upNextQueue.value.map { it.id })
    }

    private fun episode(
        id: String,
        publishTimestamp: Long,
        isCompleted: Boolean = false
    ) = EpisodeEntity(
        id = id,
        podcastId = "podcast-1",
        podcastTitle = "Test podcast",
        podcastCoverUrl = "",
        title = "Episode $id",
        description = "",
        durationSeconds = 100L,
        publishDate = "2026-01-01",
        audioUrl = "https://example.invalid/$id.mp3",
        isCompleted = isCompleted,
        publishTimestamp = publishTimestamp
    )

    private fun setCurrentEpisode(episode: EpisodeEntity) {
        val field = PodcastViewModel::class.java.getDeclaredField("_currentPlayingEpisode")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        (field.get(viewModel) as MutableStateFlow<EpisodeEntity?>).value = episode
    }

    private suspend fun awaitCurrent(id: String, timeoutMs: Long = 3_000L) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (viewModel.currentPlayingEpisode.value?.id != id && System.currentTimeMillis() < deadline) {
            dispatcher.scheduler.advanceUntilIdle()
            kotlinx.coroutines.delay(10L)
        }
        assertEquals(id, viewModel.currentPlayingEpisode.value?.id)
    }
}
