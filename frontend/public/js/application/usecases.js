export class CreateRoom {
    constructor(service, session) { this.service = service; this.session = session; }

    async execute() {
        this.session.game = await this.service.createGame(this.session.token);
        return this.session.game;
    }
}

export class JoinRoom {
    constructor(service, session) { this.service = service; this.session = session; }

    async execute(roomCode) {
        this.session.game = await this.service.joinGame(this.session.token, roomCode.trim().toUpperCase());
        return this.session.game;
    }
}

export class RefreshGame {
    constructor(service, session) { this.service = service; this.session = session; }

    async execute(gameId = this.session.game.id) {
        this.session.game = await this.service.getGame(this.session.token, gameId);
        return this.session.game;
    }
}

export class MakeMove {
    constructor(service, session) { this.service = service; this.session = session; }

    needsPromotion(from, to) {
        const piece = this.session.game.pieces[from];
        return piece?.type === "pawn" && (to[1] === "8" || to[1] === "1");
    }

    async execute(from, to, promotion) {
        const { token, game } = this.session;
        this.session.game = await this.service.makeMove(token, game.id, from + to, promotion);
        return this.session.game;
    }
}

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
            if (this.#loadedFor === position) this.session.legalMoves = moves;
        } catch (error) {
            this.#loadedFor = null;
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
