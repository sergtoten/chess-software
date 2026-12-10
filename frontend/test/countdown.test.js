// Cuenta atrás del último minuto: GameSession.countdown(ahora) con la hora pasada como parámetro.
import { test } from "node:test";
import assert from "node:assert/strict";
import { GameSession } from "../public/js/application/GameSession.js";

const START = "2026-12-10T10:00:00Z";
const T0 = Date.parse(START);

// Partida en curso cuyo último movimiento (o unión) fue en START.
function sessionWith(overrides = {}) {
    const session = new GameSession();
    session.game = {
        id: "g1", roomCode: "ABCDEF", white: { id: "u1", name: "ana" }, black: { id: "u2", name: "bea" },
        pieces: {}, turn: "white", moves: [], status: "Ongoing", result: null, lastActivity: START,
        ...overrides,
    };
    return session;
}

const secondsAfter = seconds => T0 + seconds * 1000;

test("con más de un minuto por delante no hay cuenta atrás", () => {
    assert.equal(sessionWith().countdown(secondsAfter(119)), null);
});

test("al entrar en el último minuto empieza en 60", () => {
    assert.equal(sessionWith().countdown(secondsAfter(120)), 60);
});

test("la cuenta baja con el tiempo", () => {
    const session = sessionWith();

    assert.equal(session.countdown(secondsAfter(150)), 30);
    assert.equal(session.countdown(secondsAfter(179)), 1);
});

test("redondea hacia arriba: no se enseña 0 hasta que se acaba el tiempo", () => {
    assert.equal(sessionWith().countdown(secondsAfter(179.5)), 1);
});

test("nunca baja de 0, aunque el servidor tarde en dar la partida por perdida", () => {
    const session = sessionWith();

    assert.equal(session.countdown(secondsAfter(180)), 0);
    assert.equal(session.countdown(secondsAfter(200)), 0);
});

test("sin lastActivity (p. ej. el doble ?fake) no hay cuenta atrás ni error", () => {
    assert.equal(sessionWith({ lastActivity: null }).countdown(secondsAfter(150)), null);
});
