// Punto de composición (equivalente a Main del backend): elige los adaptadores y los conecta.
// Es el único sitio que decide si se usa el backend real o los dobles en memoria.
import { API_URL } from "./config.js";
import { HttpAuthService } from "./adapters/HttpAuthService.js";
import { HttpGameService } from "./adapters/HttpGameService.js";
import { FakeAuthService } from "./adapters/FakeAuthService.js";
import { FakeGameService } from "./adapters/FakeGameService.js";
import { HttpHistoryService } from "./adapters/HttpHistoryService.js";
import { FakeHistoryService } from "./adapters/FakeHistoryService.js";
import { TabStorage } from "./adapters/TabStorage.js";
import { GameSession } from "./application/GameSession.js";
import { App } from "./ui/App.js";

const useFake = new URLSearchParams(location.search).has("fake");   // index.html?fake
const auth = useFake ? new FakeAuthService() : new HttpAuthService(API_URL);
const games = useFake ? new FakeGameService(auth) : new HttpGameService(API_URL);
const history = useFake ? new FakeHistoryService(auth) : new HttpHistoryService(API_URL);

new App(auth, games, history, new GameSession(), new TabStorage()).start();
