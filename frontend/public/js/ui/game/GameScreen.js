import { ClaimDraw, LoadLegalMoves, MakeMove, RefreshGame, Resign } from "../../application/usecases.js";
import { BoardView } from "./BoardView.js";
import { $ } from "../shared/dom.js";
import { GamePanel } from "./GamePanel.js";
import { GamePoller } from "./GamePoller.js";
import { MoveInput } from "./MoveInput.js";

export class GameScreen {
    constructor(games, app) {
        this.app = app;
        this.session = app.session;
        this.resign = new Resign(games, app.session);
        this.claimDraw = new ClaimDraw(games, app.session);
        this.loadLegalMoves = new LoadLegalMoves(games, app.session);
        this.input = new MoveInput(app.session, new MakeMove(games, app.session),
            action => this.#run(action), () => this.#render());
        this.board = new BoardView($("board"), square => this.input.click(square));
        this.panel = new GamePanel(app.session);
        this.poller = new GamePoller(new RefreshGame(games, app.session), app, () => this.panel.renderCountdown());
        app.session.subscribe(change => this.#onSessionChange(change));
    }

    bind() {
        $("resign").addEventListener("click", () =>
            this.#confirmThen("¿Seguro que quieres rendirte?", () => this.resign.execute()));
        $("draw").addEventListener("click", () =>
            this.#confirmThen("¿Declarar tablas por la regla de los 50 movimientos?", () => this.claimDraw.execute()));
        $("leave").addEventListener("click", () => this.#leave());
    }

    enter() {
        this.input.reset();
        this.#render();
        this.#refreshHints();
        this.poller.start();
    }

    stopPolling() {
        this.poller.stop();
    }

    #onSessionChange(change) {
        if (!this.session.game || $("game").hidden) return;
        this.#render();
        if (change === "game") this.#refreshHints();
    }

    async #confirmThen(question, action) {
        if (confirm(question)) await this.#run(action);
    }

    async #run(action) {
        try {
            await action();
            this.app.screens.showError(null);
        } catch (error) {
            this.app.fail(error);
            if (error.status !== 401) this.#render();
        }
    }

    #leave() {
        this.session.game = null;
        this.app.screens.showError(null);
        this.app.toLobby();
    }

    async #refreshHints() {
        try {
            await this.loadLegalMoves.execute();
        } catch (error) {
            if (error.status === 401) this.app.fail(error);
        }
    }

    #render() {
        const { selected } = this.input;
        const targets = selected ? this.session.targetsFrom(selected) : [];
        this.board.render(this.session.game, this.session.myColor(), selected, targets);
        this.panel.render();
    }
}
