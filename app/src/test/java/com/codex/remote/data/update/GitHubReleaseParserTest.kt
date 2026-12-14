package com.codex.remote.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseParserTest {
    @Test
    fun selectsHighestPhoneReleaseAndIgnoresPadAssets() {
        val payload = """
            [
              {
                "draft": false,
                "prerelease": false,
                "html_url": "https://github.com/yfszelda169/codex-over-ssh/releases/tag/v0.5.10",
                "body": "Stable update",
                "published_at": "2026-12-14T12:00:00Z",
                "assets": [
                  {
                    "name": "codex-0.6.9-pad-release.apk",
                    "browser_download_url": "https://github.com/yfszelda169/codex-over-ssh-pad/releases/download/v0.6.9-pad/codex-0.6.9-pad-release.apk",
                    "size": 400,
                    "digest": "sha256:pad"
                  },
                  {
                    "name": "codex-0.5.10-release.apk",
                    "browser_download_url": "https://github.com/yfszelda169/codex-over-ssh/releases/download/v0.5.10/codex-0.5.10-release.apk",
                    "size": 1234,
                    "digest": "sha256:phone"
                  }
                ]
              },
              {
                "draft": false,
                "prerelease": false,
                "html_url": "https://github.com/yfszelda169/codex-over-ssh/releases/tag/v0.5.9",
                "body": "Older update",
                "published_at": "2026-12-13T12:00:00Z",
                "assets": [
                  {
                    "name": "codex-0.5.9-release.apk",
                    "browser_download_url": "https://github.com/yfszelda169/codex-over-ssh/releases/download/v0.5.9/codex-0.5.9-release.apk",
                    "size": 1000,
                    "digest": "sha256:older"
                  }
                ]
              },
              {
                "draft": true,
                "prerelease": false,
                "assets": [
                  {
                    "name": "codex-0.6.0-release.apk",
                    "browser_download_url": "https://github.com/yfszelda169/codex-over-ssh/releases/download/v0.6.0/codex-0.6.0-release.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val update = GitHubReleaseParser.latestUpdate(payload, "0.5.8")

        assertEquals("0.5.10", update?.versionName)
        assertEquals(1234L, update?.assetSizeBytes)
        assertEquals("sha256:phone", update?.digest)
        assertEquals("Stable update", update?.releaseNotes)
    }

    @Test
    fun returnsNullWhenOnlyPadOrNonGitHubAssetsExist() {
        val payload = """
            [
              {
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "codex-0.5.9-pad-release.apk",
                    "browser_download_url": "https://github.com/yfszelda169/codex-over-ssh/releases/download/v0.5.9/codex-0.5.9-pad-release.apk"
                  },
                  {
                    "name": "codex-0.6.0-release.apk",
                    "browser_download_url": "https://example.com/codex-0.6.0-release.apk"
                  },
                  {
                    "name": "codex-0.5.1-fixes-release.apk",
                    "browser_download_url": "https://github.com/yfszelda169/codex-over-ssh/releases/download/v0.5.1/codex-0.5.1-fixes-release.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        assertNull(GitHubReleaseParser.latestUpdate(payload, "0.5.8"))
    }

    @Test
    fun comparesNumericVersionsInsteadOfLexicographicStrings() {
        assertEquals(1, GitHubReleaseParser.compareVersions("0.5.10", "0.5.9"))
        assertEquals(-1, GitHubReleaseParser.compareVersions("0.5.8", "0.5.10"))
        assertEquals(0, GitHubReleaseParser.compareVersions("0.5.8", "0.5.8"))
    }
}
