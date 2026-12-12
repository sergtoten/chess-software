import { test } from "node:test";
import assert from "node:assert/strict";
import { FakeAuthService } from "../public/js/adapters/fake/FakeAuthService.js";
import { FakeGameService } from "../public/js/adapters/fake/FakeGameService.js";
import { ServiceError } from "../public/js/ports/ServiceError.js";
import { GameSession } from "../public/js/application/GameSession.js";
import { MemoryStorage } from "../public/js/adapters/storage/MemoryStorage.js";
import { Login, Logout, Register, RestoreSession } from "../public/js/application/authUsecases.js";
import { CreateRoom } from "../public/js/application/usecases.js";

const PASSWORD = "12345678";

test("Register crea la cuenta y deja la sesión iniciada", async () => {
    const session = new GameSession(new MemoryStorage());
    await new Register(new FakeAuthService(), session).execute("ana", PASSWORD);

    assert.equal(session.isLoggedIn(), true);
    assert.equal(session.player.name, "ana");
});

test("Register con un nombre repetido da 409 y no inicia sesión", async () => {
    const auth = new FakeAuthService();
    await auth.register("ana", PASSWORD);
    const session = new GameSession(new MemoryStorage());

    await assert.rejects(new Register(auth, session).execute("ana", "otra-clave"),
        { status: 409, message: "username already exists" });
    assert.equal(session.isLoggedIn(), false);
});

test("Login con contraseña incorrecta da 401 y no inicia sesión", async () => {
    const auth = new FakeAuthService();
    await auth.register("ana", PASSWORD);
    const session = new GameSession(new MemoryStorage());

    await assert.rejects(new Login(auth, session).execute("ana", "incorrecta"), { status: 401 });
    assert.equal(session.isLoggedIn(), false);
    assert.equal(session.player, null);
});

test("RestoreSession con un token válido recupera el jugador", async () => {
    const auth = new FakeAuthService();
    await auth.register("ana", PASSWORD);
    const token = await auth.login("ana", PASSWORD);
    const session = new GameSession(new MemoryStorage());

    await new RestoreSession(auth, session).execute(token);
    assert.equal(session.token, token);
    assert.equal(session.player.name, "ana");
});

test("RestoreSession con un token inválido da 401 y deja la sesión vacía", async () => {
    const session = new GameSession(new MemoryStorage());
    await assert.rejects(new RestoreSession(new FakeAuthService(), session).execute("inventado"), { status: 401 });
    assert.equal(session.isLoggedIn(), false);
    assert.equal(session.player, null);
});

test("tras Logout la sesión queda vacía y el token viejo da 401 al pedir una partida", async () => {
    const auth = new FakeAuthService();
    const games = new FakeGameService(auth);
    const session = new GameSession(new MemoryStorage());
    await new Register(auth, session).execute("ana", PASSWORD);
    const { id } = await new CreateRoom(games, session).execute();
    const oldToken = session.token;

    await new Logout(auth, session).execute();
    assert.equal(session.isLoggedIn(), false);
    assert.equal(session.player, null);
    assert.equal(session.game, null);
    await assert.rejects(games.getGame(oldToken, id), { status: 401 });
});

test("Logout olvida la sesión aunque el servidor no responda", async () => {
    class OfflineAuth extends FakeAuthService {
        async logout() { throw new ServiceError(0, "No se puede conectar con el servidor"); }
    }
    const auth = new OfflineAuth();
    const session = new GameSession(new MemoryStorage());
    await new Register(auth, session).execute("ana", PASSWORD);

    await assert.rejects(new Logout(auth, session).execute(), { status: 0 });
    assert.equal(session.isLoggedIn(), false);
    assert.equal(session.player, null);
});
