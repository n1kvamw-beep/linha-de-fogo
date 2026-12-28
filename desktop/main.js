// Versão para PC: abre o jogo publicado e, sem internet, usa a cópia incluída (como a app Android).
const { app, BrowserWindow, Menu } = require('electron');
const path = require('path');

const SITE = 'https://linha-de-fogo-woad.vercel.app/';

app.commandLine.appendSwitch('autoplay-policy', 'no-user-gesture-required');

app.whenReady().then(() => {
  Menu.setApplicationMenu(null); // evita que Ctrl+W (agachar e andar) feche o jogo
  const win = new BrowserWindow({ fullscreen: true, backgroundColor: '#0b0e12' });
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('before-input-event', (e, tecla) => {
    if (tecla.type === 'keyDown' && tecla.key === 'F11') {
      win.setFullScreen(!win.isFullScreen());
      e.preventDefault();
    }
  });
  win.loadURL(SITE).catch(() => win.loadFile(path.join(__dirname, 'index.html')));
});

app.on('window-all-closed', () => app.quit());
