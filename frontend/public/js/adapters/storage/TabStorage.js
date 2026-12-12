import { SessionStorage } from "../../ports/SessionStorage.js";

const TOKEN = "chess.token";
const GAME = "chess.gameId";

export class TabStorage extends SessionStorage {
    constructor(storage = sessionStorage) {
        super();
        this.storage = storage;
    }

    loadToken() { return this.storage.getItem(TOKEN); }

    saveToken(token) { this.#save(TOKEN, token); }

    loadGameId() { return this.storage.getItem(GAME); }

    saveGameId(gameId) { this.#save(GAME, gameId); }

    #save(key, value) {
        if (value) this.storage.setItem(key, value);
        else this.storage.removeItem(key);
    }
}
