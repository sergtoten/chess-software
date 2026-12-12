import { $ } from "../shared/dom.js";

export function askPromotion() {
    const dialog = $("promotion");
    dialog.returnValue = "";
    dialog.showModal();
    return new Promise(resolve =>
        dialog.addEventListener("close", () => resolve(dialog.returnValue || null), { once: true }));
}
