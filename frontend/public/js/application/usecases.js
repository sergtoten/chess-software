// Casos de uso de interacción con las partidas. Cada uno recibe el puerto (GameService) y la sesión,
// llama al backend a través del puerto (con el token de la sesión) y deja la partida actualizada.
// No validan las reglas del ajedrez: eso lo hace el backend (si falla, el puerto lanza
// ServiceError y la UI enseña el mensaje).

export class CreateRoom {
    constructor(service, session) { this.service = service; this.session = session; }

    async execute() {
        this.session.game = await this.service.createGame(this.session.token);
        return this.session.game;
    }
}

export class JoinRoom {
    constructor(service, session) { this.service = service; this.session = session; }

    /** @param {string} roomCode */
    async execute(roomCode) {
        this.session.game = await this.service.joinGame(this.session.token, roomCode.trim().toUpperCase());
        return this.session.game;
    }
}

export class RefreshGame {
    constructor(service, session) { this.service = service; this.session = session; }

    /** @param {string} [gameId] por defecto, la partida actual */
    async execute(gameId = this.session.game.id) {
        this.session.game = await this.service.getGame(this.session.token, gameId);
        return this.session.game;
    }
}

export class MakeMove {
    constructor(service, session) { this.service = service; this.session = session; }

    /** ¿Este movimiento es un peón que llega a la última fila? (la UI pregunta entonces la pieza) */
    needsPromotion(from, to) {
        const piece = this.session.game.pieces[from];
        return piece?.type === "pawn" && (to[1] === "8" || to[1] === "1");
    }

    /** @param {string} from "e2" @param {string} to "e4" @param {string} [promotion] "Queen"... */
    async execute(from, to, promotion) {
        const { token, game } = this.session;
        this.session.game = await this.service.makeMove(token, game.id, from + to, promotion);
        return this.session.game;
    }
}

/**
 * Pide al backend mis movimientos legales para pintar las pistas del tablero.
 * Solo pregunta una vez por posición (el polling llama a menudo) y solo si me toca mover.
 * Devuelve true si la lista ha cambiado (la UI vuelve a pintar).
 */
export class LoadLegalMoves {
    #loadedFor = null;

    constructor(service, session) { this.service = service; this.session = session; }

    async execute() {
        const { token, game } = this.session;
        const position = [token, game.id, game.moves.length, game.status, this.session.isMyTurn()].join(":");
        if (position === this.#loadedFor) return false;
        this.#loadedFor = position;
        this.session.legalMoves = [];
        if (!this.session.isMyTurn()) return true;
        try {
            const moves = await this.service.legalMoves(token, game.id);
            if (this.#loadedFor === position) this.session.legalMoves = moves; // la partida no cambió mientras tanto
        } catch (error) {
            this.#loadedFor = null;                                             // se reintenta en la siguiente llamada
            throw error;
        }
        return true;
    }
}

export class ClaimDraw {
    constructor(service, session) { this.service = service; this.session = session; }

    async execute() {
        this.session.game = await this.service.claimDraw(this.session.token, this.session.game.id);
        return this.session.game;
    }
}

export class Resign {
    constructor(service, session) { this.service = service; this.session = session; }

    async execute() {
        this.session.game = await this.service.resign(this.session.token, this.session.game.id);
        return this.session.game;
    }
}
