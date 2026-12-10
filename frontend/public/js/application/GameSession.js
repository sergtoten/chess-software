/**
 * Estado de la pestaña: mi sesión (token y quién soy) y la última versión de la partida que conozco.
 * Lo comparten los casos de uso; la UI no lo consulta "por si acaso": se suscribe y la sesión le avisa
 * cuando cambia algo relevante (patrón Observer).
 *
 * Avisos: "game" (la partida es otra o ha cambiado) y "legalMoves" (han llegado otras pistas).
 * Solo se avisa si el valor cambia de verdad: el polling puede traer la misma partida mil veces.
 */
export class GameSession {
    /** @type {import("../ports/GameService.js").Game | null} */
    #game = null;
    /** @type {string[]} mis movimientos legales en la posición actual ("e2e4"); vacío si no me toca */
    #legalMoves = [];
    /** @type {Set<(change: "game"|"legalMoves") => void>} */
    #listeners = new Set();

    constructor() {
        /** @type {string | null} token de login-service; va en cada petición como Bearer */
        this.token = null;
        /** @type {import("../ports/GameService.js").Player | null} */
        this.player = null;
    }

    /**
     * @param {(change: "game"|"legalMoves") => void} listener
     * @returns {() => void} función para dejar de escuchar
     */
    subscribe(listener) {
        this.#listeners.add(listener);
        return () => this.#listeners.delete(listener);
    }

    get game() {
        return this.#game;
    }

    set game(game) {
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

    /** Olvida la sesión y la partida (logout o sesión caducada). */
    clear() {
        this.token = null;
        this.player = null;
        this.game = null;
        this.legalMoves = [];
    }

    /** @param {string} from "e2" @returns {string[]} casillas a las que puedo mover esa pieza */
    targetsFrom(from) {
        return this.legalMoves.filter(move => move.startsWith(from)).map(move => move.slice(2, 4));
    }

    /** @returns {'white'|'black'|null} mi color en la partida actual */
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
        return ["Checkmate", "Stalemate", "Resigned", "Abandoned", "TimedOut"].includes(this.game?.status);
    }

    isMyTurn() {
        return this.isInProgress() && this.game.turn === this.myColor();
    }
}
