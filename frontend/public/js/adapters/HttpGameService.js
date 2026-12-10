import { GameService } from "../ports/GameService.js";
import { request } from "./httpRequest.js";
import { toGame } from "./GameJsonMapper.js";

/**
 * Adaptador real del puerto: habla con game-service por HTTP (a través de nginx).
 * Es el único sitio del frontend que conoce rutas, métodos y parámetros de las partidas.
 *
 * Contrato usado (todas con Authorization: Bearer <token>; nginx comprueba la sesión
 * y le dice a game-service quién es el jugador):
 *   POST /                                  -> crear sala
 *   PUT  /join    roomCode                  -> unirse
 *   GET  /?id=                              -> consultar partida
 *   PUT  /        id, move[, promotion]     -> mover
 *   PUT  /resign  id                        -> rendirse
 *   PUT  /draw    id                        -> reclamar tablas (50 movimientos)
 *   GET  /moves?id=                         -> movimientos legales: {"moves":["e2e4",...]}
 * Errores: {"error": "..."} con 400, 401, 403, 404, 409 o 422.
 */
export class HttpGameService extends GameService {
    /**
     * @param {string} baseUrl  p. ej. "/api"
     * @param {typeof fetch} [fetchFn]  se inyecta en los tests para no hacer red
     */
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
