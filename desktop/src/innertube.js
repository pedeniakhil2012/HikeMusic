// YouTube InnerTube Direct Audio Stream & Search Engine for HikeMusic Desktop
const https = require('https');

const CLIENTS = [
    {
        name: 'VISIONOS',
        version: '0.1',
        apiKey: 'AIzaSyB-63vPrdThhKuerbB2N_l7Kwwcxj6yUAc',
        userAgent: 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15',
        osName: 'visionOS',
        osVersion: '1.3.21O771',
        deviceMake: 'Apple',
        deviceModel: 'RealityDevice14,1',
        gl: 'US'
    },
    {
        name: 'ANDROID_VR',
        version: '1.60.19',
        apiKey: 'AIzaSyD-p045F_WzU-vA_YgX20SCx4KAo',
        userAgent: 'com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1) gzip',
        clientId: '28',
        osName: 'Android',
        osVersion: '12',
        deviceMake: 'Oculus',
        deviceModel: 'Quest 3',
        gl: 'US'
    }
];

// In-memory stream cache
const streamCache = new Map();

function postJson(url, headers, body) {
    return new Promise((resolve, reject) => {
        const u = new URL(url);
        const reqData = JSON.stringify(body);
        const req = https.request(
            {
                hostname: u.hostname,
                path: u.pathname + u.search,
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Content-Length': Buffer.byteLength(reqData),
                    ...headers
                },
                timeout: 10000
            },
            (res) => {
                let data = '';
                res.on('data', (chunk) => (data += chunk));
                res.on('end', () => {
                    try {
                        resolve(JSON.parse(data));
                    } catch (e) {
                        reject(new Error('Invalid JSON response: ' + data.slice(0, 100)));
                    }
                });
            }
        );
        req.on('error', reject);
        req.on('timeout', () => {
            req.destroy();
            reject(new Error('Request timed out'));
        });
        req.write(reqData);
        req.end();
    });
}

function probeUrl(url, userAgent) {
    return new Promise((resolve) => {
        try {
            const u = new URL(url);
            const req = https.request(
                {
                    hostname: u.hostname,
                    path: u.pathname + u.search,
                    method: 'GET',
                    headers: {
                        'User-Agent': userAgent,
                        'Accept': 'audio/*,*/*;q=0.8',
                        'Range': 'bytes=0-1024'
                    },
                    timeout: 5000
                },
                (res) => {
                    resolve(res.statusCode === 200 || res.statusCode === 206);
                }
            );
            req.on('error', () => resolve(false));
            req.on('timeout', () => {
                req.destroy();
                resolve(false);
            });
            req.end();
        } catch {
            resolve(false);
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

    for (const client of CLIENTS) {
        try {
            const body = {
                context: {
                    client: {
                        clientName: client.name,
                        clientVersion: client.version,
                        hl: 'en',
                        gl: client.gl,
                        osName: client.osName,
                        osVersion: client.osVersion,
                        deviceMake: client.deviceMake,
                        deviceModel: client.deviceModel
                    }
                },
                videoId: videoId,
                contentCheckOk: true,
                racyCheckOk: true
            };

            const headers = {
                'User-Agent': client.userAgent,
                'X-Goog-Api-Format-Version': '1'
            };
            if (client.clientId) {
                headers['X-YouTube-Client-Name'] = client.clientId;
                headers['X-YouTube-Client-Version'] = client.version;
            }

            const url = `https://www.youtube.com/youtubei/v1/player?key=${client.apiKey}&prettyPrint=false`;
            const res = await postJson(url, headers, body);

            const status = res?.playabilityStatus?.status;
            if (status !== 'OK') continue;

            const streamingData = res?.streamingData;
            if (!streamingData) continue;

            const formats = [
                ...(streamingData.adaptiveFormats || []),
                ...(streamingData.formats || [])
            ];

            const candidates = formats
                .filter((f) => f.url && (f.mimeType?.includes('audio') || f.audioQuality))
                .map((f) => {
                    const itag = f.itag || 0;
                    const bitrate = f.bitrate || 0;
                    const isAudioOnly = f.mimeType?.includes('audio') && !f.mimeType?.includes('video');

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

                    return {
                        url: f.url,
                        itag,
                        bitrate,
                        mimeType: f.mimeType,
                        score
                    };
                })
                .sort((a, b) => b.score - a.score);

            for (const cand of candidates) {
                const playable = await probeUrl(cand.url, client.userAgent);
                if (playable) {
                    let badge = 'OPUS 160k HQ';
                    let bitrate = cand.bitrate || 160000;
                    if (cand.itag === 249) badge = 'OPUS 50k (Eco)';
                    else if (cand.itag === 139) badge = 'AAC 48k (Eco)';
                    else if (cand.itag === 250) badge = 'OPUS 70k';
                    else if (cand.itag === 140) badge = 'AAC 128k';
                    else if (cand.itag === 251) badge = 'OPUS 160k HQ';
                    else if (cand.itag === 141) badge = 'AAC 256k HQ';

                    const result = {
                        url: cand.url,
                        itag: cand.itag,
                        bitrate,
                        audioFormat: badge,
                        expiresAt: now + 5 * 3600 * 1000
                    };
                    streamCache.set(cacheKey, result);
                    return result;
                }
            }

            if (streamingData.hlsManifestUrl) {
                return {
                    url: streamingData.hlsManifestUrl,
                    itag: 0,
                    bitrate: 128000,
                    audioFormat: 'HLS Live Stream',
                    expiresAt: now + 3600 * 1000
                };
            }
        } catch (e) {
            console.warn(`InnerTube client ${client.name} error:`, e.message);
        }
    }
    return null;
}

// Fallback search using public InnerTube or Piped APIs
async function searchYouTube(query) {
    if (!query) return [];
    try {
        const body = {
            context: {
                client: {
                    clientName: 'WEB_REMIX',
                    clientVersion: '1.20240101.01.00',
                    hl: 'en',
                    gl: 'US'
                }
            },
            query: query
        };

        const res = await postJson(
            'https://music.youtube.com/youtubei/v1/search?key=AIzaSyB-63vPrdThhKuerbB2N_l7Kwwcxj6yUAc',
            {
                'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36',
                'Referer': 'https://music.youtube.com/'
            },
            body
        );

        const items = [];
        const sections = res?.contents?.tabbedSearchResultsRenderer?.tabs?.[0]?.tabRenderer?.content?.sectionListRenderer?.contents || [];

        for (const sec of sections) {
            const shelf = sec?.musicShelfRenderer || sec?.musicCardShelfRenderer;
            const contents = shelf?.contents || [];
            for (const item of contents) {
                const renderer = item.musicResponsiveListItemRenderer;
                if (!renderer) continue;
                const flexColumns = renderer.flexColumns || [];
                const title = flexColumns[0]?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.[0]?.text || '';
                const artistRuns = flexColumns[1]?.musicResponsiveListItemFlexColumnRenderer?.text?.runs || [];
                const artist = artistRuns.map(r => r.text).join('') || 'Unknown Artist';
                const videoId = renderer.playlistItemData?.videoId || renderer.overlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint?.videoId;
                const thumb = renderer.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.slice(-1)?.[0]?.url || '';

                if (videoId && title) {
                    items.push({
                        id: videoId,
                        title,
                        artist: artist.split('•')[0].trim(),
                        album: artist.includes('•') ? artist.split('•')[1].trim() : '',
                        artworkUrl: thumb.startsWith('//') ? 'https:' + thumb : thumb,
                        durationFormatted: '3:30',
                        audioFormat: 'OPUS 160k HQ'
                    });
                }
            }
        }

        if (items.length > 0) return items.slice(0, 25);
    } catch (e) {
        console.warn('YouTube search primary error:', e.message);
    }

    // Curated fallback if search fails or offline
    return getCuratedTracks().filter(
        t => t.title.toLowerCase().includes(query.toLowerCase()) || t.artist.toLowerCase().includes(query.toLowerCase())
    );
}

function getCuratedTracks() {
    return [
        {
            id: 'dQw4w9WgXcQ',
            title: 'Never Gonna Give You Up',
            artist: 'Rick Astley',
            album: 'Whenever You Need Somebody',
            artworkUrl: 'https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg',
            durationFormatted: '3:33',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: '8of5w7RgcTc',
            title: 'Pal Pal',
            artist: 'Afusic',
            album: 'Atmosphere',
            artworkUrl: 'https://i.ytimg.com/vi/8of5w7RgcTc/hqdefault.jpg',
            durationFormatted: '3:45',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'kJQP7kiw5Fk',
            title: 'Despacito',
            artist: 'Luis Fonsi ft. Daddy Yankee',
            album: 'VIDA',
            artworkUrl: 'https://i.ytimg.com/vi/kJQP7kiw5Fk/hqdefault.jpg',
            durationFormatted: '4:42',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'JGwWNGJdvx8',
            title: 'Shape of You',
            artist: 'Ed Sheeran',
            album: '÷ (Divide)',
            artworkUrl: 'https://i.ytimg.com/vi/JGwWNGJdvx8/hqdefault.jpg',
            durationFormatted: '4:24',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'fJ9rUzIMcZQ',
            title: 'Bohemian Rhapsody',
            artist: 'Queen',
            album: 'A Night at the Opera',
            artworkUrl: 'https://i.ytimg.com/vi/fJ9rUzIMcZQ/hqdefault.jpg',
            durationFormatted: '5:55',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'kXYiU_JCYtU',
            title: 'Numb',
            artist: 'Linkin Park',
            album: 'Meteora',
            artworkUrl: 'https://i.ytimg.com/vi/kXYiU_JCYtU/hqdefault.jpg',
            durationFormatted: '3:06',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'hT_nvWreIhg',
            title: 'Counting Stars',
            artist: 'OneRepublic',
            album: 'Native',
            artworkUrl: 'https://i.ytimg.com/vi/hT_nvWreIhg/hqdefault.jpg',
            durationFormatted: '4:44',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: '4NRXx6U8ABQ',
            title: 'Blinding Lights',
            artist: 'The Weeknd',
            album: 'After Hours',
            artworkUrl: 'https://i.ytimg.com/vi/4NRXx6U8ABQ/hqdefault.jpg',
            durationFormatted: '3:20',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'nfWlot6h_JM',
            title: 'Shake It Off',
            artist: 'Taylor Swift',
            album: '1989',
            artworkUrl: 'https://i.ytimg.com/vi/nfWlot6h_JM/hqdefault.jpg',
            durationFormatted: '4:02',
            audioFormat: 'OPUS 160k HQ'
        },
        {
            id: 'LsoLEjrDogU',
            title: 'Stay',
            artist: 'The Kid LAROI, Justin Bieber',
            album: 'F*CK LOVE 3: OVER YOU',
            artworkUrl: 'https://i.ytimg.com/vi/LsoLEjrDogU/hqdefault.jpg',
            durationFormatted: '2:21',
            audioFormat: 'OPUS 160k HQ'
        }
    ];
}

module.exports = {
    resolveStreamUrl,
    searchYouTube,
    getCuratedTracks
};
