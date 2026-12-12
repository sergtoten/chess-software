import { API_URL } from "./config.js";
import { HttpAuthService } from "./adapters/http/HttpAuthService.js";
import { HttpGameService } from "./adapters/http/HttpGameService.js";
import { FakeAuthService } from "./adapters/fake/FakeAuthService.js";
import { FakeGameService } from "./adapters/fake/FakeGameService.js";
import { HttpHistoryService } from "./adapters/http/HttpHistoryService.js";
import { FakeHistoryService } from "./adapters/fake/FakeHistoryService.js";
import { TabStorage } from "./adapters/storage/TabStorage.js";
import { GameSession } from "./application/GameSession.js";
import { App } from "./ui/App.js";

const useFake = new URLSearchParams(location.search).has("fake");
const auth = useFake ? new FakeAuthService() : new HttpAuthService(API_URL);
const games = useFake ? new FakeGameService(auth) : new HttpGameService(API_URL);
const history = useFake ? new FakeHistoryService(auth) : new HttpHistoryService(API_URL);

new App(auth, games, history, new GameSession(new TabStorage())).start();
