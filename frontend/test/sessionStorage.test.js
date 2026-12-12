import { test } from "node:test";
import assert from "node:assert/strict";
import { GameSession } from "../public/js/application/GameSession.js";
import { MemoryStorage } from "../public/js/adapters/storage/MemoryStorage.js";
import { TabStorage } from "../public/js/adapters/storage/TabStorage.js";

const GAME = { id: "g1", roomCode: "ABCDEF", pieces: {}, moves: [], status: "Waiting" };

function fakeBrowserStorage() {
    const items = new Map();
    return {
        items,
        getItem: key => items.get(key) ?? null,
        setItem: (key, value) => items.set(key, value),
        removeItem: key => items.delete(key),
    };
}

test("asignar el token en la sesión lo guarda en el almacenamiento", () => {
    const storage = new MemoryStorage();
    const session = new GameSession(storage);

    session.token = "t-1";

    assert.equal(storage.loadToken(), "t-1");
});

test("asignar una partida guarda su id y asignar null lo borra", () => {
    const storage = new MemoryStorage();
    const session = new GameSession(storage);

    session.game = GAME;
    assert.equal(storage.loadGameId(), "g1");

    session.game = null;
    assert.equal(storage.loadGameId(), null);
});

test("clear borra el token y la partida guardados", () => {
    const storage = new MemoryStorage();
    const session = new GameSession(storage);
    session.token = "t-1";
    session.game = GAME;

    session.clear();

    assert.equal(storage.loadToken(), null);
    assert.equal(storage.loadGameId(), null);
});

test("una sesión nueva con el mismo almacenamiento recupera lo guardado, como al recargar la pestaña", () => {
    const storage = new MemoryStorage();
    const before = new GameSession(storage);
    before.token = "t-1";
    before.game = GAME;

    const after = new GameSession(storage);

    assert.equal(after.savedToken(), "t-1");
    assert.equal(after.savedGameId(), "g1");
    assert.equal(after.isLoggedIn(), false);
});

test("TabStorage guarda y borra las claves en el almacenamiento del navegador", () => {
    const browser = fakeBrowserStorage();
    const storage = new TabStorage(browser);

    storage.saveToken("t-1");
    storage.saveGameId("g1");
    assert.equal(storage.loadToken(), "t-1");
    assert.equal(storage.loadGameId(), "g1");
    assert.equal(browser.items.size, 2);

    storage.saveToken(null);
    storage.saveGameId(null);
    assert.equal(storage.loadToken(), null);
    assert.equal(storage.loadGameId(), null);
    assert.equal(browser.items.size, 0);
});
