import { HistoryService } from "../../ports/HistoryService.js";
import { request } from "./httpRequest.js";

export class HttpHistoryService extends HistoryService {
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
