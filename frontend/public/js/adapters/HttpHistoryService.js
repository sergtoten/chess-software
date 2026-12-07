import { HistoryService } from "../ports/HistoryService.js";
import { request } from "./httpRequest.js";

/**
 * Adaptador real del puerto: habla con analytics-service por HTTP (a través de nginx).
 *
 * Contrato usado (con Authorization: Bearer <token>):
 *   GET /history -> {"games":[{"gameId","color":"White","opponent","status","moves","outcome","createdAt","finishedAt"}]}
 *   GET /stats   -> {"played","wins","losses","draws"}
 * Los campos sin valor no vienen en el JSON (p. ej. "opponent" en una sala sin rival).
 */
export class HttpHistoryService extends HistoryService {
    /**
     * @param {string} baseUrl  p. ej. "/api"
     * @param {typeof fetch} [fetchFn]  se inyecta en los tests para no hacer red
     */
    constructor(baseUrl, fetchFn = (...args) => fetch(...args)) {
        super();
        this.baseUrl = baseUrl;
        this.fetch = fetchFn;
    }

    async history(token) {
        const body = await request(this.fetch, this.baseUrl + "/history", { token });
        return body.games.map(toEntry);
    }

    stats(token) {
        return request(this.fetch, this.baseUrl + "/stats", { token });
    }
}

function toEntry(json) {
    return {
        gameId: json.gameId,
        color: json.color.toLowerCase(),
        opponent: json.opponent ?? null,
        status: json.status,
        moves: json.moves,
        outcome: json.outcome ?? null,
        createdAt: json.createdAt,
        finishedAt: json.finishedAt ?? null,
    };
}
