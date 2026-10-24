package com.hikemusic.app.data.api

import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track

object CuratedCatalog {

    val SPATIAL_EXPERIENCE_TRACKS = listOf(
        Track(
            id = "spatial_01",
            title = "Midnight Horizon (3D Dolby Stage)",
            artist = "Aetheria",
            album = "Spatial Dimensions Vol. 1",
            durationMs = 214000L,
            artworkUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-demos/riceracer_soundtrack.mp3",
            audioFormat = "OPUS 160k (Spatial Master)",
            bitRate = 160000
        ),
        Track(
            id = "spatial_02",
            title = "Cyberpunk Neon Rain",
            artist = "Synthetix",
            album = "Binaural Tokyo 2088",
            durationMs = 188000L,
            artworkUrl = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-assets/Epoq-Lepidoptera.ogg",
            audioFormat = "OPUS 160k",
            bitRate = 160000
        ),
        Track(
            id = "spatial_03",
            title = "Interstellar Gravity Well",
            artist = "Cosmos Symphony",
            album = "Deep Space Acoustic Field",
            durationMs = 245000L,
            artworkUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-demos/DDR_assets/Sevish_-__integers.mp3",
            audioFormat = "AAC 256k",
            bitRate = 256000
        ),
        Track(
            id = "spatial_04",
            title = "Lofi Rain Sanctuary",
            artist = "Komorebi Beats",
            album = "Midnight Cafe Chill",
            durationMs = 162000L,
            artworkUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-demos/riceracer_soundtrack.mp3",
            audioFormat = "OPUS 160k",
            bitRate = 160000
        ),
        Track(
            id = "spatial_05",
            title = "Sub-Bass Atmospheric Resonance",
            artist = "Quantum Low-End",
            album = "Dolby Bass Test Lab",
            durationMs = 195000L,
            artworkUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-demos/riceracer_soundtrack.mp3",
            audioFormat = "OPUS 160k",
            bitRate = 160000
        )
    )

    val TRENDING_INITIAL_TRACKS = listOf(
        Track(
            id = "trend_01",
            title = "Blinding Echoes",
            artist = "The Weeknight",
            album = "After Daylight",
            durationMs = 200000L,
            artworkUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-demos/riceracer_soundtrack.mp3",
            audioFormat = "OPUS 160k",
            bitRate = 160000
        ),
        Track(
            id = "trend_02",
            title = "Levitating Waves",
            artist = "Dua Aura",
            album = "Future Spatial Nostalgia",
            durationMs = 203000L,
            artworkUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-assets/Epoq-Lepidoptera.ogg",
            audioFormat = "OPUS 160k",
            bitRate = 160000
        ),
        Track(
            id = "trend_03",
            title = "Starboy 3D Virtualization",
            artist = "Daft Punk ft. Abel",
            album = "Electronic Masterworks",
            durationMs = 230000L,
            artworkUrl = "https://images.unsplash.com/photo-1465847899084-d164df4dedc6?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-demos/DDR_assets/Sevish_-__integers.mp3",
            audioFormat = "AAC 256k",
            bitRate = 256000
        ),
        Track(
            id = "trend_04",
            title = "Golden Hour Soundstage",
            artist = "JVKE & Virtualizer",
            album = "This Is What Spatial Feels Like",
            durationMs = 209000L,
            artworkUrl = "https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=800&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/codeskulptor-demos/DDR_assets/Sevish_-__integers.mp3",
            audioFormat = "OPUS 160k",
            bitRate = 160000
        )
    )

    val CURATED_PLAYLISTS = listOf(
        Playlist(
            id = "pl_atmos",
            title = "Dolby Atmos 3D Soundstage",
            description = "Immersive multi-directional audio mixed for headphone virtualizers",
            coverUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=800&q=80",
            trackCount = 18,
            tracks = SPATIAL_EXPERIENCE_TRACKS
        ),
        Playlist(
            id = "pl_synthwave",
            title = "Synthwave 3D & Retrowave",
            description = "Wide analog synths and deep driving basslines in virtualized space",
            coverUrl = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=800&q=80",
            trackCount = 24,
            tracks = SPATIAL_EXPERIENCE_TRACKS
        ),
        Playlist(
            id = "pl_cinema",
            title = "Cinematic Orchestral Space",
            description = "Huge acoustic reverberation emulating grand scoring stages",
            coverUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=800&q=80",
            trackCount = 15,
            tracks = SPATIAL_EXPERIENCE_TRACKS
        ),
        Playlist(
            id = "pl_lofi",
            title = "Binaural Lo-Fi Study Room",
            description = "Gentle rain and vintage rhodes in an intimate 3D room",
            coverUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=800&q=80",
            trackCount = 30,
            tracks = SPATIAL_EXPERIENCE_TRACKS
        )
    )
}
