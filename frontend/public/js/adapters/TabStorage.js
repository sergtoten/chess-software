// Recuerda, por pestaña (sessionStorage), el token de sesión y en qué partida estoy.
// Por pestaña y no localStorage: así en dos pestañas del mismo navegador se puede entrar
// con dos cuentas distintas (dos jugadores). Al cerrar la pestaña se olvida el token.

const TOKEN = "chess.token";
const GAME = "chess.gameId";

export class TabStorage {
    constructor(storage = sessionStorage) { this.storage = storage; }

    loadToken() { return this.storage.getItem(TOKEN); }

    saveToken(token) { this.#save(TOKEN, token); }

    loadGameId() { return this.storage.getItem(GAME); }

    saveGameId(gameId) { this.#save(GAME, gameId); }

    #save(key, value) {
        if (value) this.storage.setItem(key, value);
        else this.storage.removeItem(key);
    }
}
