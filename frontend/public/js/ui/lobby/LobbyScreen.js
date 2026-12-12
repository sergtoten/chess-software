import { LoadMyGames } from "../../application/historyUsecases.js";
import { CreateRoom, JoinRoom } from "../../application/usecases.js";
import { $ } from "../shared/dom.js";
import { MyGamesView } from "./MyGamesView.js";

export class LobbyScreen {
    constructor(games, history, app) {
        this.app = app;
        this.createRoom = new CreateRoom(games, app.session);
        this.joinRoom = new JoinRoom(games, app.session);
        this.myGames = new MyGamesView(new LoadMyGames(history, app.session), app);
    }

    bind() {
        $("create").addEventListener("click", () => this.app.enterGame(() => this.createRoom.execute()));
        $("join").addEventListener("click", () => this.app.enterGame(() => this.joinRoom.execute(this.#code())));
    }

    enter() {
        $("player-name").textContent = this.app.session.player.name;
        this.myGames.render();
    }

    #code() {
        const code = $("code").value.trim();
        if (!code) throw new Error("Escribe el código de la sala");
        return code;
    }
}
