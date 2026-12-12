import { RestoreSession } from "../application/authUsecases.js";
import { RefreshGame } from "../application/usecases.js";
import { $ } from "./shared/dom.js";
import { AuthScreen } from "./auth/AuthScreen.js";
import { GameScreen } from "./game/GameScreen.js";
import { LobbyScreen } from "./lobby/LobbyScreen.js";
import { Screens } from "./shared/Screens.js";

export class App {
    constructor(auth, games, history, session) {
        this.session = session;
        this.screens = new Screens();
        this.restoreSession = new RestoreSession(auth, session);
        this.refreshGame = new RefreshGame(games, session);
        this.authScreen = new AuthScreen(auth, this);
        this.lobbyScreen = new LobbyScreen(games, history, this);
        this.gameScreen = new GameScreen(games, this);
    }

    async start() {
        this.authScreen.bind();
        this.lobbyScreen.bind();
        this.gameScreen.bind();
        const token = this.session.savedToken();
        if (!token) return this.toAuth();
        try {
            await this.restoreSession.execute(token);
        } catch (error) {
            if (error.status === 401) return this.fail(error);
            this.toAuth();
            return this.screens.showError(error);
        }
        const gameId = this.session.savedGameId();
        if (gameId) await this.openGame(gameId);
        else this.toLobby();
    }

    toAuth() {
        this.gameScreen.stopPolling();
        this.screens.show("auth");
        $("username").focus();
    }

    toLobby() {
        this.gameScreen.stopPolling();
        this.screens.show("lobby");
        this.lobbyScreen.enter();
    }

    toGame() {
        this.screens.show("game");
        this.gameScreen.enter();
    }

    openGame(gameId) {
        return this.enterGame(() => this.refreshGame.execute(gameId));
    }

    async enterGame(action) {
        try {
            await action();
        } catch (error) {
            this.session.game = null;
            this.toLobby();
            return this.fail(error);
        }
        this.screens.showError(null);
        this.toGame();
    }

    forgetSession() {
        this.session.clear();
    }

    fail(error) {
        if (error.status !== 401) return this.screens.showError(error);
        this.forgetSession();
        this.toAuth();
        this.screens.showSessionExpired();
    }
}
