const { app, BrowserWindow, ipcMain } = require('electron');
const path = require('path');
const innertube = require('./innertube');

let mainWindow = null;

function createWindow() {
    const iconPath = path.join(__dirname, '../assets/icon.png');

    mainWindow = new BrowserWindow({
        width: 1240,
        height: 840,
        minWidth: 720,
        minHeight: 520,
        frame: false, // Frameless custom liquid glass titlebar
        backgroundColor: '#FFFFFF',
        titleBarStyle: 'hidden',
        icon: iconPath,
        webPreferences: {
            nodeIntegration: true,
            contextIsolation: false,
            webSecurity: false // Enables direct googlevideo streaming without CORS limitations
        }
    });

    mainWindow.loadFile(path.join(__dirname, 'index.html'));

    mainWindow.on('maximize', () => {
        mainWindow.webContents.send('window-maximized-state', true);
    });

    mainWindow.on('unmaximize', () => {
        mainWindow.webContents.send('window-maximized-state', false);
    });
}

// Window control handlers
ipcMain.on('window-minimize', () => {
    if (mainWindow) mainWindow.minimize();
});

ipcMain.on('window-maximize', () => {
    if (mainWindow) {
        if (mainWindow.isMaximized()) {
            mainWindow.unmaximize();
        } else {
            mainWindow.maximize();
        }
    }
});

ipcMain.on('window-close', () => {
    if (mainWindow) mainWindow.close();
});

// Audio & Music Streaming IPC Handlers
ipcMain.handle('resolve-stream', async (_event, { videoId, qualityTier }) => {
    return await innertube.resolveStreamUrl(videoId, qualityTier);
});

ipcMain.handle('search-music', async (_event, query) => {
    return await innertube.searchYouTube(query);
});

ipcMain.handle('get-curated', async () => {
    return innertube.getCuratedTracks();
});

ipcMain.handle('get-lyrics', async (_event, { title, artist, durationSec }) => {
    return await innertube.fetchLyrics(title, artist, durationSec);
});

app.whenReady().then(() => {
    createWindow();

    app.on('activate', () => {
        if (BrowserWindow.getAllWindows().length === 0) createWindow();
    });
});

app.on('window-all-closed', () => {
    if (process.platform !== 'darwin') app.quit();
});
