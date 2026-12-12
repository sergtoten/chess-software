import { Login, Logout, Register } from "../../application/authUsecases.js";
import { $ } from "../shared/dom.js";

const ignoreFailure = () => {};

export class AuthScreen {
    constructor(auth, app) {
        this.app = app;
        this.login = new Login(auth, app.session);
        this.register = new Register(auth, app.session);
        this.logout = new Logout(auth, app.session);
    }

    bind() {
        $("auth-form").addEventListener("submit", event => {
            event.preventDefault();
            this.#authWith(() => this.login.execute(...this.#credentials()));
        });
        $("register").addEventListener("click", () =>
            this.#authWith(() => this.register.execute(...this.#credentials())));
        $("logout").addEventListener("click", () => this.#onLogout());
    }

    #credentials() {
        const username = $("username").value.trim();
        const password = $("password").value;
        if (!username || !password) throw new Error("Escribe usuario y contraseña.");
        return [username, password];
    }

    async #authWith(action) {
        try {
            await action();
        } catch (error) {
            return this.app.screens.showError(error);
        }
        $("password").value = "";
        this.app.screens.showError(null);
        this.app.toLobby();
    }

    async #onLogout() {
        await this.logout.execute().catch(ignoreFailure);
        this.app.forgetSession();
        this.app.screens.showError(null);
        this.app.toAuth();
    }
}
