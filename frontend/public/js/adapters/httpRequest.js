import { ServiceError } from "../ports/ServiceError.js";

/**
 * Una petición al backend, común a los dos adaptadores HTTP.
 *  - Los parámetros van como formulario (application/x-www-form-urlencoded).
 *  - Con sesión, el token va en la cabecera Authorization: Bearer <token>
 *    (nunca en la URL, para que no quede en logs ni en el historial).
 *  - Un error HTTP ({"error": "..."}) o la falta de conexión se convierten en ServiceError.
 *
 * @param {typeof fetch} fetchFn
 * @param {string} url
 * @param {{ method?: string, params?: Object<string,string>, token?: string }} [options]
 * @returns {Promise<any>} el JSON de la respuesta
 */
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
