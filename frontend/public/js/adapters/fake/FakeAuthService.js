import { AuthService } from "../../ports/AuthService.js";
import { ServiceError } from "../../ports/ServiceError.js";

const SESSION_ERROR = "missing, invalid or expired session";

export class FakeAuthService extends AuthService {
    #users = new Map();
    #sessions = new Map();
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

    playerOf(token) {
        const player = this.#sessions.get(token);
        if (!player) throw new ServiceError(401, SESSION_ERROR);
        return { ...player };
    }
}
