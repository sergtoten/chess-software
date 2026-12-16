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
        this.panel = new GamePanel(app.session, ply => this.session.goToPly(ply));
        this.poller = new GamePoller(new RefreshGame(games, app.session), app, () => this.panel.renderCountdown());
        app.session.subscribe(change => this.#onSessionChange(change));
    }

    bind() {
        $("resign").addEventListener("click", () =>
            this.#confirmThen("¿Seguro que quieres rendirte?", () => this.resign.execute()));
        $("draw").addEventListener("click", () =>
            this.#confirmThen("¿Declarar tablas por la regla de los 50 movimientos?", () => this.claimDraw.execute()));
        $("leave").addEventListener("click", () => this.#leave());
        $("nav-first").addEventListener("click", () => this.session.goToPly(0));
        $("nav-prev").addEventListener("click", () => this.session.stepView(-1));
        $("nav-next").addEventListener("click", () => this.session.stepView(1));
        $("nav-last").addEventListener("click", () => this.session.goToPly(Infinity));
        $("back-to-live").addEventListener("click", () => this.session.goToPly(Infinity));
        document.addEventListener("keydown", event => this.#onKey(event));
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

    #onKey(event) {
        const inGame = this.session.game && !$("game").hidden && !$("promotion").open;
        if (!inGame || event.altKey || event.ctrlKey || event.metaKey) return;
        const actions = {
            ArrowLeft: () => this.session.stepView(-1),
            ArrowRight: () => this.session.stepView(1),
            ArrowUp: () => this.session.goToPly(0),
            ArrowDown: () => this.session.goToPly(Infinity),
        };
        if (!actions[event.key]) return;
        event.preventDefault();
        actions[event.key]();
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
        const selected = this.session.isViewingPast() ? null : this.input.selected;
        const targets = selected ? this.session.targetsFrom(selected) : [];
        this.board.render(this.session.viewedPieces(), this.session.viewedLastMove(),
            this.session.myColor(), selected, targets, this.session.checkedKingSquare());
        this.panel.render();
    }
}
