// Dirección del backend. Ni la UI ni los casos de uso la conocen: solo los adaptadores HTTP.
// nginx sirve la web y reenvía /api/... a cada servicio (mismo origen, sin CORS), y comprueba
// la sesión antes de dejar pasar a game-service. Sin nginx (Docker) no hay login, así que
// ya no se puede jugar llamando directamente a game-service.
export const API_URL = "/api";
