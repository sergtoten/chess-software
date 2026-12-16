import { $ } from "../shared/dom.js";
import { COLOR_NAMES, OUTCOME_NAMES, STATUS_NAMES } from "../shared/texts.js";

export class MyGamesView {
    constructor(loadMyGames, app) {
        this.loadMyGames = loadMyGames;
        this.app = app;
    }

    async render() {
        const list = $("history");
        list.replaceChildren();
        $("stats").textContent = "Cargando…";
        let mine;
        try {
            mine = await this.loadMyGames.execute();
        } catch (error) {
            if (error.status === 401) return this.app.fail(error);
            $("stats").textContent = "No se ha podido cargar el historial.";
            return;
        }
        $("stats").textContent = statsText(mine);
        for (const entry of mine.games) list.append(this.#item(entry));
    }

    #item(entry) {
        const button = document.createElement("button");
        button.classList.add("game-item", entry.outcome ?? "Open");
        button.append(
            span("badge", OUTCOME_NAMES[entry.outcome] ?? "En juego"),
            span("game-main", "vs " + (entry.opponent ?? "—")),
            span("game-meta", describe(entry)),
            span("game-go", "Ver ▸"));
        button.addEventListener("click", () => this.app.openGame(entry.gameId));
        const item = document.createElement("li");
        item.append(button);
        return item;
    }
}

function span(className, text) {
    const element = document.createElement("span");
    element.className = className;
    element.textContent = text;
    return element;
}

function statsText({ stats, games }) {
    const { played, wins, losses, draws } = stats;
    return played === 0 && games.length === 0
        ? "Todavía no has jugado ninguna partida."
        : `${played} terminadas · ${wins} victorias · ${losses} derrotas · ${draws} tablas`;
}

function describe(entry) {
    return [
        COLOR_NAMES[entry.color],
        STATUS_NAMES[entry.status] ?? entry.status,
        entry.moves + " mov.",
        new Date(entry.createdAt).toLocaleDateString(),
    ].filter(Boolean).join(" · ");
}
