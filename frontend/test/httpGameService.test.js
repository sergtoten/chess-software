// Adaptador HTTP probado con un fetch falso: comprueba la petición que construye
// (ruta, método, parámetros, cabecera Bearer) y la traducción del JSON/FEN al modelo del frontend.
import { test } from "node:test";
import assert from "node:assert/strict";
import { HttpGameService } from "../public/js/adapters/HttpGameService.js";

const INITIAL = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
const TOKEN = "t0k3n";

function fakeFetch(status, body) {
    const calls = [];
    const fn = async (url, init) => {
        calls.push({ url, method: init.method, headers: init.headers, params: Object.fromEntries(init.body ?? []) });
        return { ok: status < 400, status, json: async () => body };
    };
    return { fn, calls };
}

test("createGame hace POST / con el token en Authorization y traduce la partida (Gson omite los null)", async () => {
    const { fn, calls } = fakeFetch(200, {
        id: "g1", roomCode: "ABCDEF", black: { id: "p1", name: "Ana" },
        position: INITIAL, moves: [], status: "Waiting",
    });
    const game = await new HttpGameService("http://api", fn).createGame(TOKEN);

    assert.deepEqual(calls, [{
        url: "http://api/", method: "POST", headers: { Authorization: "Bearer t0k3n" }, params: {},
    }]);
    assert.equal(game.white, null);
    assert.equal(game.result, null);
    assert.equal(game.turn, "white");
    assert.equal(Object.keys(game.pieces).length, 32);
    assert.deepEqual(game.pieces.e1, { color: "white", type: "king" });
    assert.deepEqual(game.pieces.d8, { color: "black", type: "queen" });
    assert.equal(game.pieces.e4, undefined);
});

test("makeMove manda move y promotion sin datos del jugador; getGame va por query string", async () => {
    const body = { id: "g1", roomCode: "ABCDEF", position: "4k3/P7/8/8/8/8/8/4K3 b - - 0 1", moves: ["a7a8q"], status: "Ongoing" };
    const { fn, calls } = fakeFetch(200, body);
    const service = new HttpGameService("http://api", fn);

    const game = await service.makeMove(TOKEN, "g1", "a7a8", "Queen");
    await service.getGame(TOKEN, "g1");

    assert.deepEqual(calls[0].params, { id: "g1", move: "a7a8", promotion: "Queen" });
    assert.equal(calls[0].method, "PUT");
    assert.equal(calls[1].url, "http://api/?id=g1");
    assert.equal(calls[1].method, "GET");
    assert.equal(calls[1].headers.Authorization, "Bearer t0k3n");
    assert.equal(game.turn, "black");
    assert.deepEqual(game.pieces.a7, { color: "white", type: "pawn" });
});

test("getGame conserva lastActivity del backend y la deja en null si no viene", async () => {
    const body = { id: "g1", roomCode: "ABCDEF", position: INITIAL, moves: [], status: "Ongoing" };

    const withDate = fakeFetch(200, { ...body, lastActivity: "2026-12-10T10:00:00Z" });
    const game = await new HttpGameService("http://api", withDate.fn).getGame(TOKEN, "g1");
    assert.equal(game.lastActivity, "2026-12-10T10:00:00Z");

    const withoutDate = fakeFetch(200, body);
    const other = await new HttpGameService("http://api", withoutDate.fn).getGame(TOKEN, "g1");
    assert.equal(other.lastActivity, null);
});

test("getGame lee el contador de medios movimientos del FEN", async () => {
    const body = { id: "g1", roomCode: "ABCDEF", moves: [], status: "Ongoing" };
    const service = position => new HttpGameService("http://api", fakeFetch(200, { ...body, position }).fn);

    const start = await service(INITIAL).getGame(TOKEN, "g1");
    const late = await service("4k3/8/8/8/8/8/8/4K3 w - - 100 60").getGame(TOKEN, "g1");

    assert.equal(start.halfMoveClock, 0);
    assert.equal(late.halfMoveClock, 100);
});

test("legalMoves hace GET /moves?id= con Bearer y devuelve la lista de movimientos", async () => {
    const { fn, calls } = fakeFetch(200, { moves: ["g1f3", "g1h3"] });
    const moves = await new HttpGameService("http://api", fn).legalMoves(TOKEN, "g1");

    assert.deepEqual(moves, ["g1f3", "g1h3"]);
    assert.equal(calls[0].url, "http://api/moves?id=g1");
    assert.equal(calls[0].method, "GET");
    assert.deepEqual(calls[0].headers, { Authorization: "Bearer t0k3n" });
});

test("un error HTTP se convierte en ServiceError con el estado y el mensaje del backend", async () => {
    const { fn } = fakeFetch(422, { error: "illegal move" });
    await assert.rejects(new HttpGameService("http://api", fn).makeMove(TOKEN, "g1", "e2e5"),
        { name: "Error", status: 422, message: "illegal move" });
});

test("sin conexión se convierte en ServiceError con estado 0", async () => {
    const offline = async () => { throw new TypeError("fetch failed"); };
    await assert.rejects(new HttpGameService("http://api", offline).getGame(TOKEN, "g1"), { status: 0 });
});
