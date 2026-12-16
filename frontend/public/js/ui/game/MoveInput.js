import { askPromotion } from "./PromotionDialog.js";

export class MoveInput {
    constructor(session, makeMove, run, render) {
        this.session = session;
        this.makeMove = makeMove;
        this.run = run;
        this.render = render;
        this.selected = null;
    }

    reset() {
        this.selected = null;
    }

    async click(square) {
        if (!this.session.isMyTurn() || this.session.isViewingPast()) return;
        const mine = this.session.game.pieces[square]?.color === this.session.myColor();
        if (!this.selected || mine) return this.#select(mine ? square : null);
        const from = this.selected;
        this.selected = null;
        if (from === square || this.#isOutsideHints(from, square)) return this.render();
        await this.#move(from, square);
    }

    #select(square) {
        this.selected = square;
        this.render();
    }

    #isOutsideHints(from, to) {
        const hasHints = this.session.legalMoves.length > 0;
        return hasHints && !this.session.targetsFrom(from).includes(to);
    }

    async #move(from, to) {
        let promotion;
        if (this.makeMove.needsPromotion(from, to)) {
            promotion = await askPromotion();
            if (!promotion) return this.render();
        }
        await this.run(() => this.makeMove.execute(from, to, promotion));
    }
}
