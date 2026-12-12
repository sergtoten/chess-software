import { test } from "node:test";
import assert from "node:assert/strict";
import { HttpHistoryService } from "../public/js/adapters/http/HttpHistoryService.js";
import { FakeAuthService } from "../public/js/adapters/fake/FakeAuthService.js";
import { FakeHistoryService } from "../public/js/adapters/fake/FakeHistoryService.js";
import { GameSession } from "../public/js/application/GameSession.js";
import { MemoryStorage } from "../public/js/adapters/storage/MemoryStorage.js";
import { LoadMyGames } from "../public/js/application/historyUsecases.js";

function fakeFetch(status, body) {
    const calls = [];
    const fn = async (url, init) => {
        calls.push({ url, method: init.method, headers: init.headers });
        return { ok: status < 400, status, json: async () => body };
    };
    return { fn, calls };
}

test("history hace GET /history con Bearer, pasa el color a minúsculas y rellena lo que falta con null", async () => {
    const { fn, calls } = fakeFetch(200, { games: [
        { gameId: "g2", color: "Black", opponent: "bob", status: "Checkmate", moves: 4, outcome: "Win",
          createdAt: "2026-12-07T10:00:00Z", finishedAt: "2026-12-07T10:05:00Z" },
        { gameId: "g1", color: "White", status: "Waiting", moves: 0, createdAt: "2026-12-07T09:00:00Z" },
    ] });

    const games = await new HttpHistoryService("http://api", fn).history("t0k3n");

    assert.deepEqual(calls, [{ url: "http://api/history", method: "GET", headers: { Authorization: "Bearer t0k3n" } }]);
    assert.deepEqual(games, [
        { gameId: "g2", color: "black", opponent: "bob", status: "Checkmate", moves: 4, outcome: "Win",
          createdAt: "2026-12-07T10:00:00Z", finishedAt: "2026-12-07T10:05:00Z" },
        { gameId: "g1", color: "white", opponent: null, status: "Waiting", moves: 0, outcome: null,
          createdAt: "2026-12-07T09:00:00Z", finishedAt: null },
    ]);
});

test("stats hace GET /stats con Bearer y devuelve los contadores", async () => {
    const stats = { played: 3, wins: 2, losses: 1, draws: 0 };
    const { fn, calls } = fakeFetch(200, stats);

    assert.deepEqual(await new HttpHistoryService("http://api", fn).stats("t0k3n"), stats);
    assert.equal(calls[0].url, "http://api/stats");
    assert.deepEqual(calls[0].headers, { Authorization: "Bearer t0k3n" });
});

test("un 401 de nginx llega como ServiceError", async () => {
    const { fn } = fakeFetch(401, { error: "missing, invalid or expired session" });

    await assert.rejects(new HttpHistoryService("http://api", fn).history("caducado"),
        { status: 401, message: "missing, invalid or expired session" });
});

test("LoadMyGames devuelve partidas y estadísticas pidiéndolas con el token de la sesión", async () => {
    const tokens = [];
    const spy = {
        history: async token => { tokens.push(token); return [{ gameId: "g1" }]; },
        stats: async token => { tokens.push(token); return { played: 1, wins: 1, losses: 0, draws: 0 }; },
    };
    const session = new GameSession(new MemoryStorage());
    session.token = "t0k3n";

    const mine = await new LoadMyGames(spy, session).execute();

    assert.deepEqual(mine, { games: [{ gameId: "g1" }], stats: { played: 1, wins: 1, losses: 0, draws: 0 } });
    assert.deepEqual(tokens, ["t0k3n", "t0k3n"]);
});

test("LoadMyGames sin haber iniciado sesión falla con 401", async () => {
    const history = new FakeHistoryService(new FakeAuthService());

    await assert.rejects(new LoadMyGames(history, new GameSession(new MemoryStorage())).execute(), { status: 401 });
});
