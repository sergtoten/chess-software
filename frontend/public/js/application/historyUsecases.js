// Caso de uso del historial ("Mis partidas"). Solo depende del puerto HistoryService y de la sesión.

export class LoadMyGames {
    constructor(service, session) { this.service = service; this.session = session; }

    /** @returns {Promise<{ games: import("../ports/HistoryService.js").HistoryEntry[], stats: import("../ports/HistoryService.js").PlayerStats }>} */
    async execute() {
        const { token } = this.session;
        const [games, stats] = await Promise.all([this.service.history(token), this.service.stats(token)]);
        return { games, stats };
    }
}
