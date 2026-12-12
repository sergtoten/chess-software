export class Login {
    constructor(auth, session) { this.auth = auth; this.session = session; }

    async execute(username, password) {
        const token = await this.auth.login(username.trim(), password);
        this.session.player = await this.auth.currentPlayer(token);
        this.session.token = token;
        return this.session.player;
    }
}

export class Register {
    constructor(auth, session) { this.auth = auth; this.login = new Login(auth, session); }

    async execute(username, password) {
        await this.auth.register(username.trim(), password);
        return this.login.execute(username, password);
    }
}

export class RestoreSession {
    constructor(auth, session) { this.auth = auth; this.session = session; }

    async execute(token) {
        this.session.player = await this.auth.currentPlayer(token);
        this.session.token = token;
        return this.session.player;
    }
}

export class Logout {
    constructor(auth, session) { this.auth = auth; this.session = session; }

    async execute() {
        try {
            await this.auth.logout(this.session.token);
        } finally {
            this.session.clear();
        }
    }
}
