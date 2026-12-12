import { GameService } from "../../ports/GameService.js";
import { ServiceError } from "../../ports/ServiceError.js";
import { colorOf, initialPieces, isInProgress } from "./fakeGames.js";

const PROMOTION_LETTERS = { Queen: "q", Rook: "r", Bishop: "b", Knight: "n" };
const HALF_MOVES_FOR_DRAW = 100;

export class FakeGameService extends GameService {
    #games = new Map();
    #nextId = 1;

    constructor(auth) {
        super();
        this.auth = auth;
    }

    async createGame(token) {
        const player = this.auth.playerOf(token);
        const id = "game-" + this.#nextId++;
        const game = {
            id, roomCode: "ROOM" + id.slice(5).padStart(2, "0"),
            white: player, black: null,
            pieces: initialPieces(), turn: "white",
            moves: [], status: "Waiting", result: null, halfMoveClock: 0,
        };
        this.#games.set(id, game);
        return structuredClone(game);
    }

    async joinGame(token, roomCode) {
        const player = this.auth.playerOf(token);
        const game = [...this.#games.values()].find(g => g.roomCode === roomCode);
        if (!game) throw new ServiceError(404, "room not found");
        if (game.status !== "Waiting") throw new ServiceError(409, "game is not waiting for a player");
        if (game.white.id === player.id) throw new ServiceError(409, "player is already in this game");
        game.black = player;
        game.status = "Ongoing";
        return structuredClone(game);
    }

    async getGame(token, gameId) {
        this.auth.playerOf(token);
        return structuredClone(this.#find(gameId));
    }

    async makeMove(token, gameId, move, promotion) {
        const { game, color } = this.#seatOnTurn(token, gameId);
        const from = move.slice(0, 2), to = move.slice(2, 4);
        const piece = game.pieces[from];
        if (!piece || piece.color !== color) throw new ServiceError(422, "illegal move");
        delete game.pieces[from];
        game.pieces[to] = promotion ? { color, type: promotion.toLowerCase() } : piece;
        game.moves.push(move + (promotion ? PROMOTION_LETTERS[promotion] : ""));
        game.turn = color === "white" ? "black" : "white";
        return structuredClone(game);
    }

    async resign(token, gameId) {
        const { game, color } = this.#seat(token, gameId);
        game.status = "Resigned";
        game.result = color === "white" ? "BlackWins" : "WhiteWins";
        return structuredClone(game);
    }

    async claimDraw(token, gameId) {
        const { game } = this.#seatOnTurn(token, gameId);
        if (game.halfMoveClock < HALF_MOVES_FOR_DRAW) throw new ServiceError(409, "fifty-move rule not reached");
        game.status = "DrawClaimed";
        game.result = "Draw";
        return structuredClone(game);
    }

    async legalMoves(token, gameId) {
        const player = this.auth.playerOf(token);
        const game = this.#find(gameId);
        if (!colorOf(game, player)) throw new ServiceError(403, "not a player of this game");
        return [];
    }

    #seat(token, gameId) {
        const player = this.auth.playerOf(token);
        const game = this.#find(gameId);
        if (!isInProgress(game)) throw new ServiceError(409, "game is not in progress");
        const color = colorOf(game, player);
        if (!color) throw new ServiceError(403, "not a player of this game");
        return { game, color };
    }

    #seatOnTurn(token, gameId) {
        const seat = this.#seat(token, gameId);
        if (seat.color !== seat.game.turn) throw new ServiceError(409, "not your turn");
        return seat;
    }

    #find(gameId) {
        const game = this.#games.get(gameId);
        if (!game) throw new ServiceError(404, "game not found");
        return game;
    }
}
