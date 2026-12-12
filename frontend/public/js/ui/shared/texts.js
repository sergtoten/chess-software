export const COLOR_NAMES = { white: "blancas", black: "negras" };

export const STATUS_NAMES = {
    Waiting: "Esperando rival", Ongoing: "En curso", Check: "En curso", Checkmate: "Jaque mate",
    Stalemate: "Ahogado", Resigned: "Rendición", Abandoned: "Abandono",
    TimedOut: "Tiempo agotado", DrawClaimed: "Tablas (50 movimientos)",
};

export const OUTCOME_NAMES = { Win: "Victoria", Loss: "Derrota", Draw: "Tablas" };

export const SESSION_EXPIRED = "Tu sesión ha caducado. Vuelve a entrar.";

const ERROR_TEXTS = {
    "missing or malformed username": "Usuario no válido: de 3 a 30 letras, números, _ . o -.",
    "missing or malformed password": "La contraseña debe tener de 8 a 72 caracteres.",
    "username already exists": "Ese nombre de usuario ya existe.",
    "missing username or password": "Escribe usuario y contraseña.",
    "invalid username or password": "Usuario o contraseña incorrectos.",
    "missing or malformed roomCode": "El código de sala no es válido.",
    "room not found": "No existe ninguna sala con ese código.",
    "game not found": "La partida ya no existe.",
    "game is not waiting for a player": "La sala ya está llena.",
    "player is already in this game": "Ya estás en esta sala.",
    "game is not in progress": "La partida no está en curso.",
    "not a player of this game": "No juegas en esta partida.",
    "not your turn": "No es tu turno.",
    "fifty-move rule not reached": "Todavía no se pueden pedir tablas: hacen falta 50 movimientos sin capturas ni movimientos de peón.",
    "illegal move": "Movimiento ilegal.",
};

export function errorText(error) {
    return ERROR_TEXTS[error.message] ?? error.message;
}
