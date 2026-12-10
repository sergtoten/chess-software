// Tablas por los 50 movimientos: GameSession.canClaimDraw y el caso de uso ClaimDraw con un doble del puerto.
import { test } from "node:test";
import assert from "node:assert/strict";
import { ServiceError } from "../public/js/ports/ServiceError.js";
import { GameSession } from "../public/js/application/GameSession.js";
import { ClaimDraw } from "../public/js/application/usecases.js";

// Sesión de "ana" (blancas, id u1) en una partida con el contador y el estado que se indiquen.
function sessionWith({ halfMoveClock, turn = "white", status = "Ongoing" }) {
    const session = new GameSession();
    session.token = "t0k3n";
    session.player = { id: "u1", name: "ana" };
    session.game = {
        id: "g1", roomCode: "ABCDEF", white: { id: "u1", name: "ana" }, black: { id: "u2", name: "bea" },
        pieces: {}, turn, moves: [], status, result: null, lastActivity: null, halfMoveClock,
    };
    return session;
}

test("con 99 medios movimientos no se pueden pedir tablas", () => {
    assert.equal(sessionWith({ halfMoveClock: 99 }).canClaimDraw(), false);
});

test("con 100 medios movimientos y mi turno sí se pueden pedir", () => {
    assert.equal(sessionWith({ halfMoveClock: 100 }).canClaimDraw(), true);
});

test("con 100 medios movimientos pero turno del rival no se pueden pedir", () => {
    assert.equal(sessionWith({ halfMoveClock: 100, turn: "black" }).canClaimDraw(), false);
});

test("con 100 medios movimientos pero la partida terminada no se pueden pedir", () => {
    assert.equal(sessionWith({ halfMoveClock: 100, status: "Resigned" }).canClaimDraw(), false);
});

// Doble del puerto: solo claimDraw; apunta la llamada y devuelve la partida en tablas o falla a propósito.
class SpyGameService {
    calls = [];
    failure = null;

    async claimDraw(token, gameId) {
        this.calls.push({ token, gameId });
        if (this.failure) throw this.failure;
        return { ...sessionWith({ halfMoveClock: 100 }).game, status: "DrawClaimed", result: "Draw" };
    }
}

test("ClaimDraw pide las tablas con el token y deja en la sesión la partida terminada", async () => {
    const service = new SpyGameService();
    const session = sessionWith({ halfMoveClock: 100 });

    const game = await new ClaimDraw(service, session).execute();

    assert.deepEqual(service.calls, [{ token: "t0k3n", gameId: "g1" }]);
    assert.equal(game.status, "DrawClaimed");
    assert.equal(session.game.result, "Draw");
    assert.equal(session.isFinished(), true);
});

test("si el backend rechaza las tablas (409), el error se propaga y la partida no cambia", async () => {
    const service = new SpyGameService();
    service.failure = new ServiceError(409, "fifty-move rule not reached");
    const session = sessionWith({ halfMoveClock: 99 });

    await assert.rejects(new ClaimDraw(service, session).execute(), { status: 409, message: "fifty-move rule not reached" });

    assert.equal(session.game.status, "Ongoing");
});
