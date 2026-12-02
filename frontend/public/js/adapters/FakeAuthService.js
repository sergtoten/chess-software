import { AuthService } from "../ports/AuthService.js";
import { ServiceError } from "../ports/ServiceError.js";

const SESSION_ERROR = "missing, invalid or expired session";

/**
 * Doble de prueba del puerto de cuentas: usuarios y sesiones en memoria, sin red.
 * Imita los códigos de error del backend (409 nombre repetido, 401 credenciales o sesión),
 * pero no las reglas de formato del nombre ni de la contraseña.
 * FakeGameService le pregunta quién es el dueño de un token (playerOf), como hace nginx.
 */
export class FakeAuthService extends AuthService {
    #users = new Map();      // username -> { id, password }
    #sessions = new Map();   // token -> Player
    #next = 1;

    async register(username, password) {
        if (this.#users.has(username)) throw new ServiceError(409, "username already exists");
        this.#users.set(username, { id: "user-" + this.#next++, password });
    }

    async login(username, password) {
        const user = this.#users.get(username);
        if (!user || user.password !== password) throw new ServiceError(401, "invalid username or password");
        const token = "token-" + this.#next++;
        this.#sessions.set(token, { id: user.id, name: username });
        return token;
    }

    async logout(token) {
        this.#sessions.delete(token);
    }

    async currentPlayer(token) {
        return this.playerOf(token);
    }

    /** Lo usa FakeGameService: el jugador del token o 401. */
    playerOf(token) {
        const player = this.#sessions.get(token);
        if (!player) throw new ServiceError(401, SESSION_ERROR);
        return { ...player };
    }
}
