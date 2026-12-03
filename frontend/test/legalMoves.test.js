// Pistas de movimientos: caso de uso LoadLegalMoves con un doble del puerto que cuenta las llamadas,
// y GameSession.targetsFrom (de la lista UCI a las casillas de destino de una pieza).
import { test } from "node:test";
import assert from "node:assert/strict";
import { ServiceError } from "../public/js/ports/ServiceError.js";
import { GameSession } from "../public/js/application/GameSession.js";
import { LoadLegalMoves } from "../public/js/application/usecases.js";

const MOVES = ["g1f3", "g1h3", "e2e4"];

// Doble del puerto: solo legalMoves; apunta cada llamada y puede fallar a propósito.
class SpyGameService {
    calls = [];
    failure = null;

    async legalMoves(token, gameId) {
        this.calls.push({ token, gameId });
        if (this.failure) throw this.failure;
        return MOVES;
    }
}

// Sesión de "ana" (blancas) en una partida en curso; turn decide a quién le toca.
function sessionWithTurn(turn) {
    const session = new GameSession();
    session.token = "t0k3n";
    session.player = { id: "u1", name: "ana" };
    session.game = {
        id: "g1", roomCode: "ABCDEF", white: { id: "u1", name: "ana" }, black: { id: "u2", name: "bea" },
        pieces: {}, turn, moves: [], status: "Ongoing", result: null,
    };
    return session;
}

test("con mi turno pide los movimientos y los deja en la sesión", async () => {
    const service = new SpyGameService();
    const session = sessionWithTurn("white");

    const changed = await new LoadLegalMoves(service, session).execute();

    assert.equal(changed, true);
    assert.deepEqual(service.calls, [{ token: "t0k3n", gameId: "g1" }]);
    assert.deepEqual(session.legalMoves, MOVES);
});

test("si no es mi turno no llama al servicio y la lista queda vacía", async () => {
    const service = new SpyGameService();
    const session = sessionWithTurn("black");
    session.legalMoves = ["e2e4"];

    await new LoadLegalMoves(service, session).execute();

    assert.equal(service.calls.length, 0);
    assert.deepEqual(session.legalMoves, []);
});

test("dos llamadas en la misma posición: una sola petición", async () => {
    const service = new SpyGameService();
    const useCase = new LoadLegalMoves(service, sessionWithTurn("white"));

    await useCase.execute();
    const changed = await useCase.execute();

    assert.equal(changed, false);
    assert.equal(service.calls.length, 1);
});

test("tras un movimiento (posición nueva) vuelve a preguntar", async () => {
    const service = new SpyGameService();
    const session = sessionWithTurn("white");
    const useCase = new LoadLegalMoves(service, session);
    await useCase.execute();

    session.game = { ...session.game, moves: ["e2e4", "e7e5"] };   // ha vuelto a tocarme tras dos jugadas
    await useCase.execute();

    assert.equal(service.calls.length, 2);
});

test("si el servicio falla propaga el error y la siguiente llamada reintenta", async () => {
    const service = new SpyGameService();
    const session = sessionWithTurn("white");
    const useCase = new LoadLegalMoves(service, session);
    service.failure = new ServiceError(0, "No se puede conectar con el servidor");

    await assert.rejects(useCase.execute(), { status: 0 });
    assert.deepEqual(session.legalMoves, []);

    service.failure = null;
    await useCase.execute();
    assert.equal(service.calls.length, 2);
    assert.deepEqual(session.legalMoves, MOVES);
});

test("targetsFrom devuelve las casillas de destino de la pieza indicada", () => {
    const session = new GameSession();
    session.legalMoves = MOVES;

    assert.deepEqual(session.targetsFrom("g1"), ["f3", "h3"]);
    assert.deepEqual(session.targetsFrom("a2"), []);
});
