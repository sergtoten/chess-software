import { $ } from "../shared/dom.js";
import { COLOR_NAMES } from "../shared/texts.js";

export class GamePanel {
    constructor(session, onGoToPly) {
        this.session = session;
        $("moves").addEventListener("click", event => {
            const cell = event.target.closest("[data-ply]");
            if (cell) onGoToPly(Number(cell.dataset.ply));
        });
    }

    render() {
        const { game } = this.session;
        const me = this.session.myColor();
        $("room-code").textContent = game.roomCode;
        $("my-color").textContent = me ? "Juegas con " + COLOR_NAMES[me] : "Espectador";
        $("status").textContent = this.#statusText();
        $("resign").disabled = !this.session.isInProgress() || !me;
        $("draw").hidden = !this.session.canClaimDraw();
        this.#renderPlayers(me);
        this.#renderMoves();
        this.#renderNavigation();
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

    #renderPlayers(me) {
        const { game } = this.session;
        const bottom = me ?? "white";
        const top = bottom === "white" ? "black" : "white";
        for (const [slot, color] of [["top", top], ["bottom", bottom]]) {
            const bar = $("player-" + slot);
            bar.dataset.color = color;
            bar.classList.toggle("active", this.session.isInProgress() && game.turn === color);
            $("player-" + slot + "-name").textContent = game[color]?.name ?? "Esperando rival…";
            $("player-" + slot + "-tag").textContent = me === color ? "tú" : "";
        }
    }

    #renderMoves() {
        const { game, steps, viewedPly } = this.session;
        const list = $("moves");
        list.replaceChildren();
        $("moves-empty").hidden = game.moves.length > 0;
        for (let ply = 1; ply <= game.moves.length; ply += 2) {
            const row = document.createElement("div");
            row.className = "move-row";
            const number = document.createElement("span");
            number.className = "move-no";
            number.textContent = (ply + 1) / 2;
            row.append(number, this.#moveCell(ply, steps, viewedPly), this.#moveCell(ply + 1, steps, viewedPly));
            list.append(row);
        }
        const current = list.querySelector(".current");
        if (current) list.scrollTop = current.offsetTop - list.clientHeight / 2;
    }

    #moveCell(ply, steps, viewedPly) {
        const cell = document.createElement("button");
        cell.className = "move";
        if (ply > this.session.game.moves.length) {
            cell.disabled = true;
            return cell;
        }
        cell.dataset.ply = ply;
        cell.textContent = steps[ply].label + this.#suffix(ply);
        cell.classList.toggle("current", ply === viewedPly);
        return cell;
    }

    #suffix(ply) {
        const { game } = this.session;
        if (ply !== game.moves.length) return "";
        if (game.status === "Checkmate") return "#";
        return game.status === "Check" ? "+" : "";
    }

    #renderNavigation() {
        const { game, viewedPly } = this.session;
        const last = game.moves.length;
        $("nav-first").disabled = viewedPly === 0;
        $("nav-prev").disabled = viewedPly === 0;
        $("nav-next").disabled = viewedPly === last;
        $("nav-last").disabled = viewedPly === last;
        const banner = $("replay-banner");
        banner.hidden = !this.session.isViewingPast();
        $("replay-text").textContent = `Revisando la jugada ${viewedPly} de ${last}`;
    }
}
