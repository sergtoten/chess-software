import { GameService } from "../../ports/GameService.js";
import { request } from "./httpRequest.js";
import { toGame } from "./GameJsonMapper.js";

export class HttpGameService extends GameService {
    constructor(baseUrl, fetchFn = (...args) => fetch(...args)) {
        super();
        this.baseUrl = baseUrl;
        this.fetch = fetchFn;
    }

    createGame(token) {
        return this.#send(token, "POST", "/");
    }

    joinGame(token, roomCode) {
        return this.#send(token, "PUT", "/join", { roomCode });
    }

    getGame(token, gameId) {
        return this.#send(token, "GET", "/?" + new URLSearchParams({ id: gameId }));
    }

    makeMove(token, gameId, move, promotion) {
        const params = { id: gameId, move };
        if (promotion) params.promotion = promotion;
        return this.#send(token, "PUT", "/", params);
    }

    resign(token, gameId) {
        return this.#send(token, "PUT", "/resign", { id: gameId });
    }

    claimDraw(token, gameId) {
        return this.#send(token, "PUT", "/draw", { id: gameId });
    }

    async legalMoves(token, gameId) {
        const url = this.baseUrl + "/moves?" + new URLSearchParams({ id: gameId });
        const body = await request(this.fetch, url, { token });
        return body.moves;
    }

    async #send(token, method, path, params) {
        return toGame(await request(this.fetch, this.baseUrl + path, { method, params, token }));
    }
}
