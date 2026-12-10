/**
 * Puerto de servicio: lo que la aplicación necesita de game-service.
 * La UI y los casos de uso solo conocen este contrato; no saben si detrás
 * hay HTTP (HttpGameService) o un doble en memoria (FakeGameService).
 *
 * Quién juega lo dice el token de sesión (el backend lo sabe por él), así que
 * ningún método recibe el id ni el nombre del jugador.
 * Los errores llegan como ServiceError (ports/ServiceError.js).
 *
 * JavaScript no tiene interfaces: esta clase hace de "interfaz" y los
 * adaptadores la extienden y sobrescriben todos sus métodos.
 *
 * @typedef {{ id: string, name: string }} Player
 * @typedef {'white' | 'black'} Color
 * @typedef {{ color: Color, type: 'king'|'queen'|'rook'|'bishop'|'knight'|'pawn' }} Piece
 * @typedef {'Queen'|'Rook'|'Bishop'|'Knight'} PromotionKind
 * @typedef {{
 *   id: string,
 *   roomCode: string,
 *   white: Player | null,
 *   black: Player | null,
 *   pieces: Object<string, Piece>,   // casilla ("e4") -> pieza; las vacías no aparecen
 *   turn: Color,
 *   moves: string[],                 // historial en UCI: "e2e4", "e7e8q"
 *   status: 'Waiting'|'Ongoing'|'Check'|'Checkmate'|'Stalemate'|'Resigned'|'Abandoned'|'TimedOut'|'DrawClaimed',
 *   result: 'WhiteWins'|'BlackWins'|'Draw'|null,
 *   lastActivity: string | null,     // ISO: última jugada o unión; de ahí cuenta el tiempo para mover
 *   halfMoveClock: number            // medios movimientos sin captura ni peón; con 100 se pueden pedir tablas
 * }} Game
 */
export class GameService {
    /** @param {string} token @returns {Promise<Game>} */
    createGame(token) { throw new Error("not implemented"); }

    /** @param {string} token @param {string} roomCode @returns {Promise<Game>} */
    joinGame(token, roomCode) { throw new Error("not implemented"); }

    /** @param {string} token @param {string} gameId @returns {Promise<Game>} */
    getGame(token, gameId) { throw new Error("not implemented"); }

    /**
     * @param {string} token @param {string} gameId
     * @param {string} move  "e2e4"
     * @param {PromotionKind} [promotion]
     * @returns {Promise<Game>}
     */
    makeMove(token, gameId, move, promotion) { throw new Error("not implemented"); }

    /** @param {string} token @param {string} gameId @returns {Promise<Game>} */
    resign(token, gameId) { throw new Error("not implemented"); }

    /** Tablas por la regla de los 50 movimientos; solo las puede pedir quien tiene el turno.
     *  @param {string} token @param {string} gameId @returns {Promise<Game>} */
    claimDraw(token, gameId) { throw new Error("not implemented"); }

    /**
     * Movimientos legales del jugador del token en la posición actual, en UCI ("e2e4").
     * Lista vacía si no es su turno o la partida no está en curso.
     * @param {string} token @param {string} gameId @returns {Promise<string[]>}
     */
    legalMoves(token, gameId) { throw new Error("not implemented"); }
}
