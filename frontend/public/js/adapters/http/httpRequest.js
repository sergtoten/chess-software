import { ServiceError } from "../../ports/ServiceError.js";

export async function request(fetchFn, url, { method = "GET", params, token } = {}) {
    const headers = token ? { Authorization: "Bearer " + token } : {};
    let response;
    try {
        response = await fetchFn(url, {
            method,
            headers,
            body: params ? new URLSearchParams(params) : undefined,
        });
    } catch {
        throw new ServiceError(0, "No se puede conectar con el servidor");
    }
    const body = await response.json().catch(() => ({}));
    if (!response.ok) throw new ServiceError(response.status, body.error ?? "Error " + response.status);
    return body;
}
