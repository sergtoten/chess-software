import { HistoryService } from "../../ports/HistoryService.js";

export class FakeHistoryService extends HistoryService {
    constructor(auth) {
        super();
        this.auth = auth;
    }

    async history(token) {
        this.auth.playerOf(token);
        return [];
    }

    async stats(token) {
        this.auth.playerOf(token);
        return { played: 0, wins: 0, losses: 0, draws: 0 };
    }
}
