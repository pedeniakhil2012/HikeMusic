// YouTube Direct Streaming & Search Engine for HikeMusic Desktop
const https = require('https');

let ytdlInstance = null;
async function getYtdl() {
    if (!ytdlInstance) {
        const ytdlModule = await import('@distube/ytdl-core');
        const YtdlClass = ytdlModule.Ytdl || (ytdlModule.default && ytdlModule.default.Ytdl) || ytdlModule.default;
        ytdlInstance = typeof YtdlClass === 'function' ? new YtdlClass() : YtdlClass;
    }
    return ytdlInstance;
}

const streamCache = new Map();

function searchYouTubeInnerTube(query) {
    return new Promise((resolve) => {
        try {
            const payload = JSON.stringify({
                context: {
                    client: {
                        clientName: 'WEB',
                        clientVersion: '2.20240101.00.00',
                        hl: 'en',
                        gl: 'US'
                    }
                },
                query: query
            });

            const req = https.request({
                hostname: 'www.youtube.com',
                path: '/youtubei/v1/search',
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36',
                    'Origin': 'https://www.youtube.com',
                    'Referer': 'https://www.youtube.com/'
                },
                timeout: 8000
            }, res => {
                let body = '';
                res.on('data', c => body += c);
                res.on('end', () => {
                    try {
                        const data = JSON.parse(body);
                        const sections = data?.contents?.twoColumnSearchResultsRenderer?.primaryContents?.sectionListRenderer?.contents || [];
                        const tracks = [];

                        for (const sec of sections) {
                            const items = sec?.itemSectionRenderer?.contents || [];
                            for (const it of items) {
                                const vr = it.videoRenderer || it.compactVideoRenderer;
                                if (vr && vr.videoId) {
                                    const title = vr.title?.runs?.[0]?.text || vr.title?.simpleText || 'Unknown Title';
                                    const artist = vr.ownerText?.runs?.[0]?.text || vr.shortBylineText?.runs?.[0]?.text || 'YouTube Music';
                                    const durationText = vr.lengthText?.simpleText || vr.lengthText?.runs?.[0]?.text || '3:30';

                                    let artwork = `https://i.ytimg.com/vi/${vr.videoId}/maxresdefault.jpg`;
                                    const thumbs = vr.thumbnail?.thumbnails;
                                    if (thumbs && thumbs.length > 0) {
                                        const largest = thumbs[thumbs.length - 1].url;
                                        artwork = largest.replace(/=w\d+-h\d+[^?]*/, '=w1080-h1080-l90-rj');
                                    }

                                    tracks.push({
                                        id: vr.videoId,
                                        title,
                                        artist,
                                        album: 'Single',
                                        durationFormatted: durationText,
                                        artworkUrl: artwork,
                                        audioFormat: 'OPUS 160k HQ'
                                    });
                                }
                            }
                        }

                        if (tracks.length > 0) {
                            resolve(tracks.slice(0, 30));
                        } else {
                            resolve(getCuratedTracks());
                        }
                    } catch (err) {
                        console.warn('InnerTube search parse error:', err.message);
                        resolve(getCuratedTracks());
                    }
                });
            });

            req.on('error', (err) => {
                console.warn('InnerTube search request error:', err.message);
                resolve(getCuratedTracks());
            });

            req.on('timeout', () => {
                req.destroy();
                resolve(getCuratedTracks());
            });

            req.write(payload);
            req.end();
        } catch (e) {
            resolve(getCuratedTracks());
        }
    });
}

async function resolveStreamUrl(videoId, qualityTier = 'MAX_QUALITY') {
    if (!videoId) return null;
    const cacheKey = `${videoId}:${qualityTier}`;
    const cached = streamCache.get(cacheKey);
    const now = Date.now();
    if (cached && cached.expiresAt > now + 60000) {
        return cached;
    }

    try {
        const ytdl = await getYtdl();
        const info = await ytdl.getInfo(`https://www.youtube.com/watch?v=${videoId}`);
        const audioFormats = info.formats.filter(f => f.hasAudio && f.url);

        if (audioFormats.length === 0) {
            console.error('No audio formats found for', videoId);
            return null;
        }

        const scored = audioFormats.map(f => {
            const itag = f.itag || 0;
            const bitrate = f.bitrate || (f.audioBitrate ? f.audioBitrate * 1000 : 0);
            const isAudioOnly = !f.hasVideo;

            let score = 0;
            switch (qualityTier) {
                case 'DATA_SAVER':
                    if (itag === 249) score = 10000000 - bitrate;
                    else if (itag === 139) score = 9500000 - bitrate;
                    else if (itag === 250) score = 8000000 - bitrate;
                    else if (isAudioOnly) score = 6000000 - bitrate;
                    else score = 2000000 - bitrate;
                    break;
                case 'STANDARD_QUALITY':
                    if (itag === 250) score = 10000000;
                    else if (itag === 249) score = 9000000;
                    else if (itag === 139) score = 8500000;
                    else if (itag === 140) score = 8000000;
                    else if (isAudioOnly) score = 6000000 - Math.abs(bitrate - 70000);
                    else score = 2000000;
                    break;
                case 'HIGH_QUALITY':
                    if (itag === 140) score = 10000000;
                    else if (itag === 251) score = 9000000;
                    else if (itag === 250) score = 8000000;
                    else if (isAudioOnly) score = 7000000 - Math.abs(bitrate - 128000);
                    else score = 3000000;
                    break;
                case 'MAX_QUALITY':
                default:
                    if (itag === 141) score = 12000000 + bitrate;
                    else if (itag === 251) score = 11000000 + bitrate;
                    else if (itag === 140) score = 9000000 + bitrate;
                    else if (isAudioOnly) score = 8000000 + bitrate;
                    else score = 3000000 + bitrate;
                    break;
            }
            return { format: f, score };
        }).sort((a, b) => b.score - a.score);

        const chosen = scored[0]?.format;
        if (chosen && chosen.url) {
            let badge = 'OPUS 160k HQ';
            if (chosen.itag === 249) badge = 'OPUS 50k (Eco)';
            else if (chosen.itag === 139) badge = 'AAC 48k (Eco)';
            else if (chosen.itag === 250) badge = 'OPUS 70k';
            else if (chosen.itag === 140) badge = 'AAC 128k';
            else if (chosen.itag === 251) badge = 'OPUS 160k HQ';
            else if (chosen.itag === 141) badge = 'AAC 256k HQ';

            const result = {
                url: chosen.url,
                itag: chosen.itag,
                bitrate: chosen.bitrate || 160000,
                audioFormat: badge,
                expiresAt: now + 5 * 3600 * 1000
            };
            streamCache.set(cacheKey, result);
            return result;
        }
    } catch (e) {
        console.error('Stream resolution error via ytdl for', videoId, e.message);
    }
    return null;
}

function getCuratedTracks() {
    return [
        {
            id: '4NRXx6U8ABQ',
            title: 'Midnight Horizon (3D Dolby Stage)',
            artist: 'Aetheria',
            album: 'Spatial Dimensions Vol. 1',
            durationFormatted: '3:34',
            artworkUrl: 'https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=800&q=80',
            audioFormat: 'OPUS 160k (Spatial Master)'
        },
        {
            id: 'Dx5qFachd3A',
            title: 'Cyberpunk Neon Rain',
            artist: 'Synthetix',
            album: 'Binaural Tokyo 2088',
            durationFormatted: '3:08',
            artworkUrl: 'https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=800&q=80',
            audioFormat: 'OPUS 160k'
        },
        {
            id: 'UDVtMYqUAyw',
            title: 'Interstellar Gravity Well',
            artist: 'Cosmos Symphony',
            album: 'Deep Space Acoustic Field',
            durationFormatted: '4:05',
            artworkUrl: 'https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=800&q=80',
            audioFormat: 'AAC 256k'
        },
        {
            id: '50VNCymT-Cs',
            title: 'Lofi Rain Sanctuary',
            artist: 'Komorebi Beats',
            album: 'Midnight Cafe Chill',
            durationFormatted: '2:42',
            artworkUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=800&q=80',
            audioFormat: 'OPUS 160k'
        },
        {
            id: 'JGwWNGJdvx8',
            title: 'Sub-Bass Atmospheric Resonance',
            artist: 'Quantum Low-End',
            album: 'Dolby Bass Test Lab',
            durationFormatted: '3:15',
            artworkUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=800&q=80',
            audioFormat: 'OPUS 160k'
        },
        {
            id: '8xg3vE8Ie_E',
            title: 'Love Story',
            artist: 'Taylor Swift',
            album: 'Fearless',
            durationFormatted: '3:55',
            artworkUrl: 'https://i.ytimg.com/vi/8xg3vE8Ie_E/maxresdefault.jpg',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: '4NRXx6U8ABQ',
            title: 'Blinding Lights',
            artist: 'The Weeknd',
            album: 'After Hours',
            durationFormatted: '3:20',
            artworkUrl: 'https://i.ytimg.com/vi/4NRXx6U8ABQ/maxresdefault.jpg',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'JGwWNGJdvx8',
            title: 'Shape of You',
            artist: 'Ed Sheeran',
            album: '÷ (Divide)',
            durationFormatted: '4:24',
            artworkUrl: 'https://i.ytimg.com/vi/JGwWNGJdvx8/maxresdefault.jpg',
            audioFormat: 'OPUS 160k HQ'
        }
    ];
}

function fetchLyrics(title, artist, durationSec = 0) {
    return new Promise((resolve) => {
        const cleanTitle = (title || '')
            .replace(/\(.*?\)|\[.*?\]/g, '')
            .replace(/official\s*(music\s*)?(video|audio|visualizer|lyric\s*video)/gi, '')
            .replace(/ft\.?|feat\.?/gi, '')
            .trim();
        const cleanArtist = (artist || '')
            .replace(/-\s*Topic/i, '')
            .replace(/VEVO/i, '')
            .trim();

        const qTitle = encodeURIComponent(cleanTitle);
        const qArtist = encodeURIComponent(cleanArtist);
        const durParam = durationSec > 0 ? `&duration=${Math.floor(durationSec)}` : '';
        const exactUrl = `https://lrclib.net/api/get?track_name=${qTitle}&artist_name=${qArtist}${durParam}`;

        const req = https.get(exactUrl, {
            headers: { 'User-Agent': 'HikeMusic Desktop/2.0 (Windows NT 10.0; Win64; x64)' },
            timeout: 6000
        }, (res) => {
            let body = '';
            res.on('data', c => body += c);
            res.on('end', () => {
                if (res.statusCode === 200) {
                    try {
                        const json = JSON.parse(body);
                        if (json.syncedLyrics || json.plainLyrics) {
                            return resolve({
                                isSynced: !!json.syncedLyrics,
                                syncedLyrics: json.syncedLyrics || null,
                                plainLyrics: json.plainLyrics || null
                            });
                        }
                    } catch (e) {}
                }

                // Fallback to search query
                const searchUrl = `https://lrclib.net/api/search?q=${encodeURIComponent(cleanTitle + ' ' + cleanArtist)}`;
                https.get(searchUrl, {
                    headers: { 'User-Agent': 'HikeMusic Desktop/2.0 (Windows NT 10.0; Win64; x64)' },
                    timeout: 6000
                }, (sRes) => {
                    let sBody = '';
                    sRes.on('data', c => sBody += c);
                    sRes.on('end', () => {
                        if (sRes.statusCode === 200) {
                            try {
                                const list = JSON.parse(sBody);
                                if (Array.isArray(list) && list.length > 0) {
                                    for (const it of list) {
                                        if (it.syncedLyrics || it.plainLyrics) {
                                            return resolve({
                                                isSynced: !!it.syncedLyrics,
                                                syncedLyrics: it.syncedLyrics || null,
                                                plainLyrics: it.plainLyrics || null
                                            });
                                        }
                                    }
                                }
                            } catch (e) {}
                        }
                        resolve(null);
                    });
                }).on('error', () => resolve(null));
            });
        });

        req.on('error', () => resolve(null));
    });
}

module.exports = {
    resolveStreamUrl,
    searchYouTube: searchYouTubeInnerTube,
    getCuratedTracks,
    fetchLyrics
};
