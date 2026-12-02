/** Error que devuelven los adaptadores de los puertos: código HTTP (0 = sin conexión) y mensaje del backend. */
export class ServiceError extends Error {
    /** @param {number} status @param {string} message */
    constructor(status, message) {
        super(message);
        this.status = status;
    }
}
