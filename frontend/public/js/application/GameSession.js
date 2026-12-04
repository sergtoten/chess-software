/**
 * Estado de la pestaña: mi sesión (token y quién soy) y la última versión de la partida que conozco.
 * Lo comparten los casos de uso; la UI solo lo lee para pintar.
 */
export class GameSession {
    constructor() {
        /** @type {string | null} token de login-service; va en cada petición como Bearer */
        this.token = null;
        /** @type {import("../ports/GameService.js").Player | null} */
        this.player = null;
        /** @type {import("../ports/GameService.js").Game | null} */
        this.game = null;
        /** @type {string[]} mis movimientos legales en la posición actual ("e2e4"); vacío si no me toca */
        this.legalMoves = [];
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
        return ["Checkmate", "Stalemate", "Resigned", "Abandoned"].includes(this.game?.status);
    }

    isMyTurn() {
        return this.isInProgress() && this.game.turn === this.myColor();
    }
}
