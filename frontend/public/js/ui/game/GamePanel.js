import { $ } from "../shared/dom.js";
import { COLOR_NAMES } from "../shared/texts.js";

export class GamePanel {
    constructor(session) {
        this.session = session;
    }

    render() {
        const { game } = this.session;
        const me = this.session.myColor();
        $("room-code").textContent = game.roomCode;
        $("white-name").textContent = game.white?.name ?? "—";
        $("black-name").textContent = game.black?.name ?? "—";
        $("my-color").textContent = me ? "Juegas con " + COLOR_NAMES[me] : "Espectador";
        $("status").textContent = this.#statusText();
        $("resign").disabled = !this.session.isInProgress() || !me;
        $("draw").hidden = !this.session.canClaimDraw();
        this.#renderMoves(game.moves);
        this.renderCountdown();
    }

    renderCountdown() {
        const seconds = this.session.game ? this.session.countdown(Date.now()) : null;
        const element = $("countdown");
        element.hidden = seconds === null;
        if (seconds === null) return;
        element.textContent = this.session.isMyTurn()
            ? `⏱ Te quedan ${seconds} s para mover o perderás por tiempo.`
            : `⏱ Al jugador con el turno le quedan ${seconds} s para mover.`;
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
        const list = $("moves");
        list.replaceChildren();
        for (let i = 0; i < moves.length; i += 2) {
            const item = document.createElement("li");
            item.textContent = moves[i] + (moves[i + 1] ? "  " + moves[i + 1] : "");
            list.append(item);
        }
    }
}
