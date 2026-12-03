// Adaptador HTTP de cuentas probado con un fetch falso: comprueba la petición que construye
// (ruta, método, cuerpo, cabecera Bearer) y la traducción de la respuesta.
import { test } from "node:test";
import assert from "node:assert/strict";
import { HttpAuthService } from "../public/js/adapters/HttpAuthService.js";

function fakeFetch(status, body) {
    const calls = [];
    const fn = async (url, init) => {
        calls.push({ url, method: init.method, headers: init.headers, params: Object.fromEntries(init.body ?? []) });
        return { ok: status < 400, status, json: async () => body };
    };
    return { fn, calls };
}

test("register hace POST /register con usuario y contraseña en el cuerpo y sin Authorization", async () => {
    const { fn, calls } = fakeFetch(201, { id: "u1" });
    await new HttpAuthService("http://api", fn).register("ana", "12345678");

    assert.deepEqual(calls, [{
        url: "http://api/register", method: "POST", headers: {}, params: { username: "ana", password: "12345678" },
    }]);
});

test("login hace POST /login y devuelve el token", async () => {
    const { fn, calls } = fakeFetch(200, { token: "t0k3n", userId: "u1" });
    const token = await new HttpAuthService("http://api", fn).login("ana", "12345678");

    assert.equal(token, "t0k3n");
    assert.equal(calls[0].url, "http://api/login");
    assert.equal(calls[0].method, "POST");
    assert.deepEqual(calls[0].params, { username: "ana", password: "12345678" });
});

test("currentPlayer hace GET /session con Bearer y traduce userId/username a id/name", async () => {
    const { fn, calls } = fakeFetch(200, { userId: "u1", username: "ana" });
    const player = await new HttpAuthService("http://api", fn).currentPlayer("t0k3n");

    assert.deepEqual(player, { id: "u1", name: "ana" });
    assert.equal(calls[0].url, "http://api/session");
    assert.equal(calls[0].method, "GET");
    assert.deepEqual(calls[0].headers, { Authorization: "Bearer t0k3n" });
});

test("logout hace POST /logout con Bearer", async () => {
    const { fn, calls } = fakeFetch(200, { status: "logged out" });
    await new HttpAuthService("http://api", fn).logout("t0k3n");

    assert.equal(calls[0].url, "http://api/logout");
    assert.equal(calls[0].method, "POST");
    assert.deepEqual(calls[0].headers, { Authorization: "Bearer t0k3n" });
});

test("un login rechazado se convierte en ServiceError 401 con el mensaje del backend", async () => {
    const { fn } = fakeFetch(401, { error: "invalid username or password" });
    await assert.rejects(new HttpAuthService("http://api", fn).login("ana", "mal"),
        { status: 401, message: "invalid username or password" });
});
