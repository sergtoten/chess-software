import { SessionStorage } from "../../ports/SessionStorage.js";

export class MemoryStorage extends SessionStorage {
    #token = null;
    #gameId = null;

    loadToken() { return this.#token; }

    saveToken(token) { this.#token = token; }

    loadGameId() { return this.#gameId; }

    saveGameId(gameId) { this.#gameId = gameId; }
}
