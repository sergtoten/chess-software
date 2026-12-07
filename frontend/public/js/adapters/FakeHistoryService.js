import { HistoryService } from "../ports/HistoryService.js";

/**
 * Doble de prueba del puerto: sin data lake ni analytics-service.
 * Comprueba el token como nginx (401 si no vale) y devuelve un historial vacío.
 */
export class FakeHistoryService extends HistoryService {
    /** @param {import("./FakeAuthService.js").FakeAuthService} auth */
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
