import { $ } from "./dom.js";
import { SESSION_EXPIRED, errorText } from "./texts.js";

const SCREENS = ["auth", "lobby", "game"];

export class Screens {
    show(name) {
        SCREENS.forEach(id => $(id).hidden = id !== name);
    }

    showError(error) {
        $("error").textContent = error ? errorText(error) : "";
    }

    showSessionExpired() {
        $("error").textContent = SESSION_EXPIRED;
    }
}
