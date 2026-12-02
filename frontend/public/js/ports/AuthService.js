/**
 * Puerto de servicio de cuentas y sesiones (register-service y login-service).
 * Igual que GameService: la UI y los casos de uso solo conocen este contrato;
 * detrás hay HTTP (HttpAuthService) o un doble en memoria (FakeAuthService).
 * Los errores llegan como ServiceError (ports/ServiceError.js).
 *
 * @typedef {{ id: string, name: string }} Player   // el usuario con sesión
 */
export class AuthService {
    /** Crea la cuenta. @param {string} username @param {string} password @returns {Promise<void>} */
    register(username, password) { throw new Error("not implemented"); }

    /** Abre una sesión. @returns {Promise<string>} el token */
    login(username, password) { throw new Error("not implemented"); }

    /** Cierra la sesión del token. @param {string} token @returns {Promise<void>} */
    logout(token) { throw new Error("not implemented"); }

    /** ¿De quién es este token? 401 si no existe o ha caducado. @returns {Promise<Player>} */
    currentPlayer(token) { throw new Error("not implemented"); }
}
