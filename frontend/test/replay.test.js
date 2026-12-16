import { test } from "node:test";
import assert from "node:assert/strict";
import { replay } from "../public/js/application/replay.js";
import { GameSession } from "../public/js/application/GameSession.js";
import { MemoryStorage } from "../public/js/adapters/storage/MemoryStorage.js";

const last = moves => replay(moves).at(-1);

test("la posición inicial tiene 32 piezas", () => {
    assert.equal(Object.keys(replay([])[0].pieces).length, 32);
});

test("un movimiento normal mueve la pieza y deja su etiqueta", () => {
    const step = last(["e2e4", "g8f6"]);
    assert.deepEqual(step.pieces.f6, { color: "black", type: "knight" });
    assert.equal(step.pieces.g8, undefined);
    assert.equal(step.label, "Nf6");
    assert.equal(replay(["e2e4"])[1].label, "e4");
});

test("las posiciones anteriores no cambian al avanzar", () => {
    const steps = replay(["e2e4", "e7e5"]);
    assert.ok(steps[0].pieces.e2);
    assert.equal(steps[1].pieces.e2, undefined);
    assert.equal(steps[1].pieces.e4.type, "pawn");
});

test("captura: peón captura con columna de origen y caballo con x", () => {
    assert.equal(last(["e2e4", "d7d5", "e4d5"]).label, "exd5");
    assert.equal(last(["g1f3", "d7d5", "f3e5", "d5d4", "e5c6"]).label, "Nc6");
    assert.equal(last(["e2e4", "d7d5", "e4d5"]).pieces.d5.color, "white");
});

test("enroque corto mueve la torre", () => {
    const step = last(["e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6", "e1g1"]);
    assert.equal(step.label, "O-O");
    assert.equal(step.pieces.g1.type, "king");
    assert.equal(step.pieces.f1.type, "rook");
    assert.equal(step.pieces.h1, undefined);
});

test("enroque largo mueve la torre", () => {
    const step = last(["d2d4", "d7d5", "b1c3", "b8c6", "c1f4", "c8f5", "d1d2", "d8d7", "e1c1"]);
    assert.equal(step.label, "O-O-O");
    assert.equal(step.pieces.c1.type, "king");
    assert.equal(step.pieces.d1.type, "rook");
    assert.equal(step.pieces.a1, undefined);
});

test("comer al paso retira el peón capturado", () => {
    const step = last(["e2e4", "a7a6", "e4e5", "d7d5", "e5d6"]);
    assert.equal(step.pieces.d5, undefined);
    assert.equal(step.pieces.d6.color, "white");
    assert.equal(step.label, "exd6");
});

test("promoción cambia el tipo de pieza", () => {
    const moves = ["a2a4", "b7b5", "a4b5", "a7a6", "b5a6", "c8b7", "a6b7", "b8c6", "b7a8n"];
    const step = last(moves);
    assert.deepEqual(step.pieces.a8, { color: "white", type: "knight" });
    assert.equal(step.label, "bxa8=N");
});

function sessionWith(moves) {
    const session = new GameSession(new MemoryStorage());
    session.game = { id: "g1", moves, pieces: { e4: { color: "white", type: "pawn" } }, status: "Ongoing" };
    return session;
}

test("sin navegar se ve la partida en vivo", () => {
    const session = sessionWith(["e2e4", "e7e5"]);
    assert.equal(session.isViewingPast(), false);
    assert.equal(session.viewedPly, 2);
    assert.equal(session.viewedLastMove(), "e7e5");
    assert.equal(session.viewedPieces(), session.game.pieces);
});

test("al retroceder se ve la posición anterior y al llegar al final se vuelve a vivo", () => {
    const session = sessionWith(["e2e4", "e7e5"]);
    session.stepView(-1);
    assert.equal(session.isViewingPast(), true);
    assert.equal(session.viewedLastMove(), "e2e4");
    assert.equal(session.viewedPieces().e5, undefined);
    session.stepView(1);
    assert.equal(session.isViewingPast(), false);
});

test("goToPly limita al rango y 0 es la posición inicial", () => {
    const session = sessionWith(["e2e4", "e7e5"]);
    session.goToPly(-5);
    assert.equal(session.viewedPly, 0);
    assert.equal(session.viewedLastMove(), null);
    session.goToPly(Infinity);
    assert.equal(session.isViewingPast(), false);
});

test("si llega una jugada nueva mientras revisas, sigues en la jugada que mirabas", () => {
    const session = sessionWith(["e2e4", "e7e5"]);
    session.goToPly(1);
    session.game = { ...session.game, moves: ["e2e4", "e7e5", "g1f3"] };
    assert.equal(session.viewedPly, 1);
    assert.equal(session.isViewingPast(), true);
});

test("al cambiar de partida se vuelve a la vista en vivo", () => {
    const session = sessionWith(["e2e4", "e7e5"]);
    session.goToPly(0);
    session.game = { id: "g2", moves: [], pieces: {}, status: "Waiting" };
    assert.equal(session.isViewingPast(), false);
});

test("la vista avisa a los suscritos", () => {
    const session = sessionWith(["e2e4"]);
    const changes = [];
    session.subscribe(change => changes.push(change));
    session.goToPly(0);
    assert.deepEqual(changes, ["view"]);
});

function checkSession(status, turn, pieces) {
    const session = new GameSession(new MemoryStorage());
    session.game = { id: "g1", moves: ["f2f3", "e7e5", "g2g4", "d8h4"], pieces, status, turn };
    return session;
}

const kings = { e1: { color: "white", type: "king" }, e8: { color: "black", type: "king" } };

test("en jaque o jaque mate se marca el rey del bando al que le toca", () => {
    assert.equal(checkSession("Check", "white", kings).checkedKingSquare(), "e1");
    assert.equal(checkSession("Checkmate", "black", kings).checkedKingSquare(), "e8");
});

test("sin jaque, o mirando jugadas anteriores, no se marca ningún rey", () => {
    assert.equal(checkSession("Ongoing", "white", kings).checkedKingSquare(), null);
    assert.equal(checkSession("Resigned", "white", kings).checkedKingSquare(), null);
    const session = checkSession("Checkmate", "white", kings);
    session.goToPly(2);
    assert.equal(session.checkedKingSquare(), null);
});
