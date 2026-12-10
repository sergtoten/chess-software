import { BoardView } from "./BoardView.js";
import { Login, Logout, Register, RestoreSession } from "../application/authUsecases.js";
import { ClaimDraw, CreateRoom, JoinRoom, LoadLegalMoves, MakeMove, RefreshGame, Resign } from "../application/usecases.js";
import { LoadMyGames } from "../application/historyUsecases.js";

const POLL_MS = 1500;
const COLOR_NAMES = { white: "blancas", black: "negras" };
const STATUS_NAMES = {
    Waiting: "Esperando rival", Ongoing: "En curso", Check: "En curso", Checkmate: "Jaque mate",
    Stalemate: "Ahogado", Resigned: "Rendición", Abandoned: "Abandono",
    TimedOut: "Tiempo agotado", DrawClaimed: "Tablas (50 movimientos)",
};
const OUTCOME_NAMES = { Win: "Victoria", Loss: "Derrota", Draw: "Tablas" };
const SESSION_EXPIRED = "Tu sesión ha caducado. Vuelve a entrar.";

// Mensajes del backend (en inglés, ver docs del contrato) traducidos para el usuario.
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

/**
 * Adaptador de entrada: traduce clics y formularios a casos de uso y pinta el resultado.
 * Solo habla con los puertos a través de los casos de uso; nunca hace fetch.
 * Tres pantallas: acceso (login/registro) → lobby (crear/unirse) → partida.
 */
export class App {
    /**
     * @param {import("../ports/AuthService.js").AuthService} auth
     * @param {import("../ports/GameService.js").GameService} games
     * @param {import("../ports/HistoryService.js").HistoryService} history
     * @param {import("../application/GameSession.js").GameSession} session
     * @param {import("../adapters/TabStorage.js").TabStorage} storage
     */
    constructor(auth, games, history, session, storage) {
        this.session = session;
        this.storage = storage;
        this.login = new Login(auth, session);
        this.register = new Register(auth, session);
        this.restoreSession = new RestoreSession(auth, session);
        this.logout = new Logout(auth, session);
        this.createRoom = new CreateRoom(games, session);
        this.joinRoom = new JoinRoom(games, session);
        this.refreshGame = new RefreshGame(games, session);
        this.makeMove = new MakeMove(games, session);
        this.resign = new Resign(games, session);
        this.claimDraw = new ClaimDraw(games, session);
        this.loadLegalMoves = new LoadLegalMoves(games, session);
        this.loadMyGames = new LoadMyGames(history, session);
        this.selected = null;
        this.pollTimer = null;
        this.countdownTimer = null;

        this.$ = id => document.getElementById(id);
        this.board = new BoardView(this.$("board"), square => this.#onSquareClick(square));
        // Observer: venga de donde venga el cambio (mi movimiento, el polling, un abandono...), se pinta aquí.
        session.subscribe(change => this.#onSessionChange(change));
    }

    #onSessionChange(change) {
        if (!this.session.game || this.$("game").hidden) return;
        this.#render();
        if (change === "game") this.#refreshHints();
    }

    async start() {
        this.$("auth-form").addEventListener("submit", event => {
            event.preventDefault();
            this.#authWith(() => this.login.execute(...this.#credentials()));
        });
        this.$("register").addEventListener("click", () =>
            this.#authWith(() => this.register.execute(...this.#credentials())));
        this.$("logout").addEventListener("click", () => this.#onLogout());
        this.$("create").addEventListener("click", () => this.#enterWith(() => this.createRoom.execute()));
        this.$("join").addEventListener("click", () => this.#enterWith(() => this.joinRoom.execute(this.#code())));
        this.$("resign").addEventListener("click", () => this.#onResign());
        this.$("draw").addEventListener("click", () => this.#onClaimDraw());
        this.$("leave").addEventListener("click", () => this.#leave());

        // Al recargar la pestaña: si hay token, se comprueba y se vuelve al lobby o a la partida.
        const token = this.storage.loadToken();
        if (!token) return this.#showAuth();
        try {
            await this.restoreSession.execute(token);
        } catch (error) {
            if (error.status === 401) return this.#handleError(error);
            this.#showAuth();                     // p. ej. sin conexión: se ve el motivo y se puede reintentar
            return this.#showError(error);
        }
        const gameId = this.storage.loadGameId();
        if (gameId) await this.#enterWith(() => this.refreshGame.execute(gameId));
        else this.#showLobby();
    }

    // --- acceso ---

    #credentials() {
        const username = this.$("username").value.trim();
        const password = this.$("password").value;
        if (!username || !password) throw new Error("Escribe usuario y contraseña.");
        return [username, password];
    }

    async #authWith(action) {
        try {
            await action();
        } catch (error) {
            return this.#showError(error);
        }
        this.storage.saveToken(this.session.token);
        this.$("password").value = "";
        this.#showError(null);
        this.#showLobby();
    }

    async #onLogout() {
        try {
            await this.logout.execute();
        } catch {
            // aunque el backend no responda, la pestaña ya ha olvidado la sesión
        }
        this.#forgetSession();
        this.#showError(null);
        this.#showAuth();
    }

    #showAuth() {
        this.#stopPolling();
        this.$("auth").hidden = false;
        this.$("lobby").hidden = true;
        this.$("game").hidden = true;
        this.$("username").focus();
    }

    #forgetSession() {
        this.session.clear();
        this.storage.saveToken(null);
        this.storage.saveGameId(null);
    }

    // --- lobby ---

    #code() {
        const code = this.$("code").value.trim();
        if (!code) throw new Error("Escribe el código de la sala");
        return code;
    }

    async #enterWith(action) {
        try {
            await action();
        } catch (error) {
            this.storage.saveGameId(null);
            this.#showLobby();
            return this.#handleError(error);
        }
        this.storage.saveGameId(this.session.game.id);
        this.#showError(null);
        this.#showGame();
    }

    #showLobby() {
        this.#stopPolling();
        this.$("player-name").textContent = this.session.player.name;
        this.$("auth").hidden = true;
        this.$("lobby").hidden = false;
        this.$("game").hidden = true;
        this.#renderMyGames();
    }

    /** Historial y estadísticas (analytics-service). Si falla, el lobby sigue funcionando. */
    async #renderMyGames() {
        const list = this.$("history");
        list.replaceChildren();
        this.$("stats").textContent = "Cargando…";
        let mine;
        try {
            mine = await this.loadMyGames.execute();
        } catch (error) {
            if (error.status === 401) return this.#handleError(error);
            this.$("stats").textContent = "No se ha podido cargar el historial.";
            return;
        }
        const { played, wins, losses, draws } = mine.stats;
        this.$("stats").textContent = played === 0 && mine.games.length === 0
            ? "Todavía no has jugado ninguna partida."
            : `${played} terminadas · ${wins} victorias · ${losses} derrotas · ${draws} tablas`;
        for (const entry of mine.games) list.append(this.#historyItem(entry));
    }

    #historyItem(entry) {
        const button = document.createElement("button");
        if (entry.outcome) button.classList.add(entry.outcome);
        const parts = [
            "vs " + (entry.opponent ?? "—"),
            COLOR_NAMES[entry.color],
            STATUS_NAMES[entry.status] ?? entry.status,
            OUTCOME_NAMES[entry.outcome],
            entry.moves + " mov.",
            new Date(entry.createdAt).toLocaleString(),
        ];
        button.textContent = parts.filter(Boolean).join(" · ");
        // Abrir la partida: tablero en su última posición y lista de movimientos (game-service).
        button.addEventListener("click", () => this.#enterWith(() => this.refreshGame.execute(entry.gameId)));
        const item = document.createElement("li");
        item.append(button);
        return item;
    }

    // --- partida ---

    #showGame() {
        this.$("auth").hidden = true;
        this.$("lobby").hidden = true;
        this.$("game").hidden = false;
        this.selected = null;
        this.#render();
        this.#refreshHints();
        this.#startPolling();
    }

    #leave() {
        this.storage.saveGameId(null);
        this.session.game = null;
        this.#showError(null);
        this.#showLobby();
    }

    async #onSquareClick(square) {
        if (!this.session.isMyTurn()) return;
        const piece = this.session.game.pieces[square];
        const mine = piece?.color === this.session.myColor();

        if (!this.selected || mine) {            // seleccionar (o cambiar de pieza)
            this.selected = mine ? square : null;
            return this.#render();
        }
        const from = this.selected;
        this.selected = null;
        if (from === square) return this.#render();
        // Con las pistas cargadas, un clic fuera de ellas solo deselecciona (sin pedir al backend un 422).
        // Si no hay pistas (doble ?fake, o aún no han llegado), decide el backend como siempre.
        const hasHints = this.session.legalMoves.length > 0;
        if (hasHints && !this.session.targetsFrom(from).includes(square)) return this.#render();

        let promotion;
        if (this.makeMove.needsPromotion(from, square)) {
            promotion = await this.#askPromotion();
            if (!promotion) return this.#render();
        }
        await this.#run(() => this.makeMove.execute(from, square, promotion));
    }

    async #onResign() {
        if (!confirm("¿Seguro que quieres rendirte?")) return;
        await this.#run(() => this.resign.execute());
    }

    async #onClaimDraw() {
        if (!confirm("¿Declarar tablas por la regla de los 50 movimientos?")) return;
        await this.#run(() => this.claimDraw.execute());
    }

    #askPromotion() {
        const dialog = this.$("promotion");
        dialog.returnValue = "";
        dialog.showModal();
        return new Promise(resolve =>
            dialog.addEventListener("close", () => resolve(dialog.returnValue || null), { once: true }));
    }

    async #run(action) {
        try {
            await action();                       // si la partida cambia, la sesión avisa y se repinta sola
            this.#showError(null);
        } catch (error) {
            if (error.status === 401) return this.#handleError(error);
            this.#showError(error);
            this.#render();                       // la partida no cambió: solo quitar la selección
        }
    }

    // --- polling: el rival mueve en otra pestaña/equipo; preguntamos cada POLL_MS ---

    #startPolling() {
        this.#stopPolling();
        const tick = async () => {
            if (this.session.isFinished()) return;
            try {
                await this.refreshGame.execute();     // solo avisa (y repinta) si la partida ha cambiado
            } catch (error) {
                if (error.status === 401) return this.#handleError(error);
                this.#showError(error);
            }
            this.pollTimer = setTimeout(tick, POLL_MS);
        };
        this.pollTimer = setTimeout(tick, POLL_MS);
        this.countdownTimer = setInterval(() => this.#renderCountdown(), 1000);
    }

    #stopPolling() {
        clearTimeout(this.pollTimer);
        clearInterval(this.countdownTimer);
        this.pollTimer = null;
        this.countdownTimer = null;
    }

    // --- errores ---

    /** 401 = la sesión ya no vale (caducada, cerrada en otro sitio...): vuelta a la pantalla de acceso. */
    #handleError(error) {
        if (error.status !== 401) return this.#showError(error);
        this.#forgetSession();
        this.#showAuth();
        this.$("error").textContent = SESSION_EXPIRED;
    }

    #showError(error) {
        this.$("error").textContent = error ? (ERROR_TEXTS[error.message] ?? error.message) : "";
    }

    // --- pintar ---

    #render() {
        const { game } = this.session;
        const me = this.session.myColor();
        const targets = this.selected ? this.session.targetsFrom(this.selected) : [];
        this.board.render(game, me, this.selected, targets);
        this.$("room-code").textContent = game.roomCode;
        this.$("white-name").textContent = game.white?.name ?? "—";
        this.$("black-name").textContent = game.black?.name ?? "—";
        this.$("my-color").textContent = me ? "Juegas con " + COLOR_NAMES[me] : "Espectador";
        this.$("status").textContent = this.#statusText();
        this.$("resign").disabled = !this.session.isInProgress() || !me;
        this.$("draw").hidden = !this.session.canClaimDraw();
        this.#renderMoves(game.moves);
        this.#renderCountdown();
    }

    /** Último minuto antes de perder por tiempo: aviso para quien tiene el turno y para su rival. */
    #renderCountdown() {
        const seconds = this.session.game ? this.session.countdown(Date.now()) : null;
        const element = this.$("countdown");
        element.hidden = seconds === null;
        if (seconds === null) return;
        element.textContent = this.session.isMyTurn()
            ? `⏱ Te quedan ${seconds} s para mover o perderás por tiempo.`
            : `⏱ Al jugador con el turno le quedan ${seconds} s para mover.`;
    }

    /** Pide las pistas si la posición ha cambiado; si llegan nuevas, la sesión avisa y se repinta. */
    async #refreshHints() {
        try {
            await this.loadLegalMoves.execute();
        } catch (error) {
            if (error.status === 401) this.#handleError(error);
            // otro fallo: sin pistas; se puede mover igual y el backend valida
        }
    }

    #statusText() {
        const { game } = this.session;
        switch (game.status) {
            case "Waiting": return "Esperando rival… comparte el código de la sala.";
            case "Checkmate": return "Jaque mate. " + this.#resultText();
            case "Stalemate": return "Tablas por ahogado.";
            case "Resigned": return "Rendición. " + this.#resultText();
            case "Abandoned": return "Abandono por desconexión. " + this.#resultText();
            case "DrawClaimed": return "Tablas por la regla de los 50 movimientos.";
            case "TimedOut": return "Tiempo agotado: no se movió a tiempo. " + this.#resultText();
        }
        const check = game.status === "Check" ? "¡Jaque! " : "";
        return check + (this.session.isMyTurn() ? "Tu turno." : "Turno del rival.");
    }

    #resultText() {
        const result = this.session.game.result;
        if (result === "Draw") return "Tablas.";
        const winner = result === "WhiteWins" ? "white" : "black";
        const you = this.session.myColor() === winner ? " ¡Has ganado!" : " Has perdido.";
        return "Ganan " + COLOR_NAMES[winner] + "." + you;
    }

    #renderMoves(moves) {
        const list = this.$("moves");
        list.replaceChildren();
        for (let i = 0; i < moves.length; i += 2) {
            const item = document.createElement("li");
            item.textContent = moves[i] + (moves[i + 1] ? "  " + moves[i + 1] : "");
            list.append(item);
        }
    }
}
