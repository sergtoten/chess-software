export class LoadMyGames {
    constructor(service, session) { this.service = service; this.session = session; }

    async execute() {
        const { token } = this.session;
        const [games, stats] = await Promise.all([this.service.history(token), this.service.stats(token)]);
        return { games, stats };
    }
}
