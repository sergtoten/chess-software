import { AuthService } from "../ports/AuthService.js";
import { request } from "./httpRequest.js";

/**
 * Adaptador real del puerto de cuentas: habla por HTTP (a través de nginx) con
 * register-service y login-service.
 *
 * Contrato usado:
 *   POST /register  username, password   -> 201 {"id"}               (register-service)
 *   POST /login     username, password   -> 200 {"token","userId"}   (login-service)
 *   POST /logout    Bearer               -> 200                       (login-service)
 *   GET  /session   Bearer               -> 200 {"userId","username"} (login-service)
 * Errores: {"error": "..."} con 400, 401 o 409.
 */
export class HttpAuthService extends AuthService {
    /**
     * @param {string} baseUrl  p. ej. "/api"
     * @param {typeof fetch} [fetchFn]  se inyecta en los tests para no hacer red
     */
    constructor(baseUrl, fetchFn = (...args) => fetch(...args)) {
        super();
        this.baseUrl = baseUrl;
        this.fetch = fetchFn;
    }

    async register(username, password) {
        await request(this.fetch, this.baseUrl + "/register", { method: "POST", params: { username, password } });
    }

    async login(username, password) {
        const body = await request(this.fetch, this.baseUrl + "/login", { method: "POST", params: { username, password } });
        return body.token;
    }

    async logout(token) {
        await request(this.fetch, this.baseUrl + "/logout", { method: "POST", token });
    }

    async currentPlayer(token) {
        const body = await request(this.fetch, this.baseUrl + "/session", { token });
        return { id: body.userId, name: body.username };
    }
}
