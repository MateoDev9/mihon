package tachiyomi.domain.release.interactor

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.release.model.Release
import tachiyomi.domain.release.service.ReleaseService

class GetApplicationReleaseTest {

    private lateinit var getApplicationRelease: GetApplicationRelease
    private lateinit var releaseService: ReleaseService

    @BeforeEach
    fun beforeEach() {
        releaseService = mockk()

        getApplicationRelease = GetApplicationRelease(releaseService)
    }

    @Test
    fun atlasOnlyOffersNewerBuildsFromItsOwnRelease() = runTest {
        val repo = "MateoDev9/mihon"
        val base = "https://github.com/$repo/releases"
        val args = GetApplicationRelease.Arguments(false, false, 0, "Atlas-40", repo, atlasBuild = 40)
        val newer = Release("atlas-41", "notes", "$base/tag/atlas-41", "$base/download/atlas-41/Mihon-Atlas.apk")
        coEvery { releaseService.latest(any()) } returns newer
        getApplicationRelease.await(args) shouldBe GetApplicationRelease.Result.NewUpdate(newer)
        for (code in listOf(41, 42)) {
            getApplicationRelease.await(args.copy(atlasBuild = code)) shouldBe GetApplicationRelease.Result.NoNewUpdate
        }
        for (wrong in listOf(
            newer.copy(version = "v0.22.0"),
            newer.copy(version = "atlas-42-rc"),
            newer.copy(downloadLink = "https://example.org/Mihon-Atlas.apk"),
            newer.copy(releaseLink = "$base/tag/atlas-40"),
        )) {
            coEvery { releaseService.latest(any()) } returns wrong
            getApplicationRelease.await(args) shouldBe GetApplicationRelease.Result.NoNewUpdate
        }
    }

    @Test
    fun `When has update but is nightly expect new update`() = runTest {
        val release = Release(
            "r2000",
            "info",
            "http://example.com/release_link",
            "http://example.com/release_link.apk",
        )

        coEvery { releaseService.latest(any()) } returns release

        val result = getApplicationRelease.await(
            GetApplicationRelease.Arguments(
                isFoss = false,
                isNightly = true,
                commitCount = 1000,
                versionName = "",
                repository = "test",
            ),
        )

        (result as GetApplicationRelease.Result.NewUpdate).release shouldBe GetApplicationRelease.Result.NewUpdate(
            release,
        ).release
    }

    @Test
    fun `When has update expect new update`() = runTest {
        val release = Release(
            "v2.0.0",
            "info",
            "http://example.com/release_link",
            "http://example.com/release_link.apk",
        )

        coEvery { releaseService.latest(any()) } returns release

        val result = getApplicationRelease.await(
            GetApplicationRelease.Arguments(
                isFoss = false,
                isNightly = false,
                commitCount = 0,
                versionName = "v1.0.0",
                repository = "test",
            ),
        )

        (result as GetApplicationRelease.Result.NewUpdate).release shouldBe GetApplicationRelease.Result.NewUpdate(
            release,
        ).release
    }

    @Test
    fun `When has no update expect no new update`() = runTest {
        val release = Release(
            "v1.0.0",
            "info",
            "http://example.com/release_link",
            "http://example.com/release_link.apk",
        )

        coEvery { releaseService.latest(any()) } returns release

        val result = getApplicationRelease.await(
            GetApplicationRelease.Arguments(
                isFoss = false,
                isNightly = false,
                commitCount = 0,
                versionName = "v2.0.0",
                repository = "test",
            ),
        )

        result shouldBe GetApplicationRelease.Result.NoNewUpdate
    }
}
