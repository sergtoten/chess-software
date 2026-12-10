/**
 * Puerto de servicio: lo que la aplicación necesita de analytics-service
 * (el historial y las estadísticas del jugador, sacados del data lake).
 * Como en GameService, quién pregunta lo dice el token de sesión.
 * Los errores llegan como ServiceError (ports/ServiceError.js).
 *
 * @typedef {{
 *   gameId: string,
 *   color: 'white' | 'black',
 *   opponent: string | null,          // null si nadie se unió todavía
 *   status: string,                   // Waiting, Ongoing, Check, Checkmate, Stalemate, Resigned, Abandoned, TimedOut, DrawClaimed
 *   moves: number,
 *   outcome: 'Win' | 'Loss' | 'Draw' | null,   // null si no ha terminado
 *   createdAt: string,                // ISO
 *   finishedAt: string | null
 * }} HistoryEntry
 * @typedef {{ played: number, wins: number, losses: number, draws: number }} PlayerStats
 */
export class HistoryService {
    /** Partidas del jugador, la más reciente primero. @param {string} token @returns {Promise<HistoryEntry[]>} */
    history(token) { throw new Error("not implemented"); }

    /** @param {string} token @returns {Promise<PlayerStats>} */
    stats(token) { throw new Error("not implemented"); }
}
