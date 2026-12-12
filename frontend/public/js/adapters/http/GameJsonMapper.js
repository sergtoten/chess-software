const FEN_PIECES = {
    k: "king", q: "queen", r: "rook", b: "bishop", n: "knight", p: "pawn",
};
const FILES = "abcdefgh";

export function toGame(json) {
    const [placement, turn, , , halfMoveClock] = json.position.split(" ");
    return {
        id: json.id,
        roomCode: json.roomCode,
        white: json.white ?? null,
        black: json.black ?? null,
        pieces: piecesOf(placement),
        turn: turn === "w" ? "white" : "black",
        moves: json.moves ?? [],
        status: json.status,
        result: json.result ?? null,
        lastActivity: json.lastActivity ?? null,
        halfMoveClock: Number(halfMoveClock),
    };
}

function piecesOf(placement) {
    const pieces = {};
    placement.split("/").forEach((row, index) => {
        const rank = 8 - index;
        let file = 0;
        for (const symbol of row) {
            if (/\d/.test(symbol)) {
                file += Number(symbol);
                continue;
            }
            pieces[FILES[file] + rank] = {
                color: symbol === symbol.toUpperCase() ? "white" : "black",
                type: FEN_PIECES[symbol.toLowerCase()],
            };
            file++;
        }
    });
    return pieces;
}
