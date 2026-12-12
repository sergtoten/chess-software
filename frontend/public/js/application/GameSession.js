const MOVE_TIMEOUT_SECONDS = 180;
const COUNTDOWN_FROM_SECONDS = 60;
const HALF_MOVES_FOR_DRAW = 100;

export class GameSession {
    #token = null;
    #game = null;
    #legalMoves = [];
    #listeners = new Set();
    #storage;

    constructor(storage) {
        this.#storage = storage;
        this.player = null;
    }

    get token() {
        return this.#token;
    }

    set token(token) {
        this.#token = token;
        this.#storage.saveToken(token);
    }

    savedToken() {
        return this.#storage.loadToken();
    }

    savedGameId() {
        return this.#storage.loadGameId();
    }

    subscribe(listener) {
        this.#listeners.add(listener);
        return () => this.#listeners.delete(listener);
    }

    get game() {
        return this.#game;
    }

    set game(game) {
        this.#storage.saveGameId(game?.id ?? null);
        if (JSON.stringify(game) === JSON.stringify(this.#game)) return;
        this.#game = game;
        this.#notify("game");
    }

    get legalMoves() {
        return this.#legalMoves;
    }

    set legalMoves(moves) {
        if (moves.join() === this.#legalMoves.join()) return;
        this.#legalMoves = moves;
        this.#notify("legalMoves");
    }

    #notify(change) {
        this.#listeners.forEach(listener => listener(change));
    }

    isLoggedIn() {
        return this.token !== null;
    }

    clear() {
        this.token = null;
        this.player = null;
        this.game = null;
        this.legalMoves = [];
    }

    targetsFrom(from) {
        return this.legalMoves.filter(move => move.startsWith(from)).map(move => move.slice(2, 4));
    }

    myColor() {
        if (!this.game || !this.player) return null;
        if (this.game.white?.id === this.player.id) return "white";
        if (this.game.black?.id === this.player.id) return "black";
        return null;
    }

    isInProgress() {
        return this.game?.status === "Ongoing" || this.game?.status === "Check";
    }

    isFinished() {
        return ["Checkmate", "Stalemate", "Resigned", "Abandoned", "TimedOut", "DrawClaimed"].includes(this.game?.status);
    }

    countdown(nowMs) {
        if (!this.isInProgress() || !this.game.lastActivity) return null;
        const deadline = Date.parse(this.game.lastActivity) + MOVE_TIMEOUT_SECONDS * 1000;
        const secondsLeft = Math.max(0, Math.ceil((deadline - nowMs) / 1000));
        return secondsLeft <= COUNTDOWN_FROM_SECONDS ? secondsLeft : null;
    }

    canClaimDraw() {
        return this.isMyTurn() && this.game.halfMoveClock >= HALF_MOVES_FOR_DRAW;
    }

    isMyTurn() {
        return this.isInProgress() && this.game.turn === this.myColor();
    }
}
