import { AuthService } from "../../ports/AuthService.js";
import { request } from "./httpRequest.js";

export class HttpAuthService extends AuthService {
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
