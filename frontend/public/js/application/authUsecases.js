// Casos de uso de cuentas y sesión. Reciben el puerto (AuthService) y la sesión de la pestaña.
// No validan el formato del nombre ni de la contraseña: lo hace register-service
// (si falla, el puerto lanza ServiceError y la UI enseña el mensaje).

export class Login {
    constructor(auth, session) { this.auth = auth; this.session = session; }

    /** Abre la sesión y pregunta quién soy (el nombre tal como lo guarda el backend). */
    async execute(username, password) {
        const token = await this.auth.login(username.trim(), password);
        this.session.player = await this.auth.currentPlayer(token);
        this.session.token = token;
        return this.session.player;
    }
}

export class Register {
    constructor(auth, session) { this.auth = auth; this.login = new Login(auth, session); }

    /** Crea la cuenta y entra directamente con ella. */
    async execute(username, password) {
        await this.auth.register(username.trim(), password);
        return this.login.execute(username, password);
    }
}

export class RestoreSession {
    constructor(auth, session) { this.auth = auth; this.session = session; }

    /** Al recargar la pestaña: comprueba que el token guardado sigue valiendo (401 si no). */
    async execute(token) {
        this.session.player = await this.auth.currentPlayer(token);
        this.session.token = token;
        return this.session.player;
    }
}

export class Logout {
    constructor(auth, session) { this.auth = auth; this.session = session; }

    /** Cierra la sesión en el backend; aunque falle (p. ej. sin conexión), la pestaña la olvida. */
    async execute() {
        try {
            await this.auth.logout(this.session.token);
        } finally {
            this.session.clear();
        }
    }
}
