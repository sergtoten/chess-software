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
        if (entry.outcome) button.classList.add(entry.outcome);
        button.textContent = describe(entry);
        button.addEventListener("click", () => this.app.openGame(entry.gameId));
        const item = document.createElement("li");
        item.append(button);
        return item;
    }
}

function statsText({ stats, games }) {
    const { played, wins, losses, draws } = stats;
    return played === 0 && games.length === 0
        ? "Todavía no has jugado ninguna partida."
        : `${played} terminadas · ${wins} victorias · ${losses} derrotas · ${draws} tablas`;
}

function describe(entry) {
    return [
        "vs " + (entry.opponent ?? "—"),
        COLOR_NAMES[entry.color],
        STATUS_NAMES[entry.status] ?? entry.status,
        OUTCOME_NAMES[entry.outcome],
        entry.moves + " mov.",
        new Date(entry.createdAt).toLocaleString(),
    ].filter(Boolean).join(" · ");
}
