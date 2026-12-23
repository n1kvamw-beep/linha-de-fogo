// necessário para o navegador permitir instalar o site; não guarda nada em cache, para as atualizações chegarem logo
self.addEventListener("install", () => self.skipWaiting());
self.addEventListener("activate", e => e.waitUntil(self.clients.claim()));
self.addEventListener("fetch", () => {});
