const POLL_MS = 1500;
const COUNTDOWN_MS = 1000;

export class GamePoller {
    #pollTimer = null;
    #countdownTimer = null;

    constructor(refreshGame, app, onCountdown) {
        this.refreshGame = refreshGame;
        this.app = app;
        this.onCountdown = onCountdown;
    }

    start() {
        this.stop();
        this.#pollTimer = setTimeout(() => this.#tick(), POLL_MS);
        this.#countdownTimer = setInterval(this.onCountdown, COUNTDOWN_MS);
    }

    stop() {
        clearTimeout(this.#pollTimer);
        clearInterval(this.#countdownTimer);
        this.#pollTimer = null;
        this.#countdownTimer = null;
    }

    async #tick() {
        if (this.app.session.isFinished()) return;
        try {
            await this.refreshGame.execute();
        } catch (error) {
            this.app.fail(error);
            if (error.status === 401) return;
        }
        this.#pollTimer = setTimeout(() => this.#tick(), POLL_MS);
    }
}
