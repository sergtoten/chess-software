const BACK_RANK = ["rook", "knight", "bishop", "queen", "king", "bishop", "knight", "rook"];

export function isInProgress(game) {
    return game.status === "Ongoing" || game.status === "Check";
}

export function colorOf(game, player) {
    if (game.white?.id === player.id) return "white";
    if (game.black?.id === player.id) return "black";
    return null;
}

export function initialPieces() {
    const pieces = {};
    [..."abcdefgh"].forEach((file, i) => {
        pieces[file + "1"] = { color: "white", type: BACK_RANK[i] };
        pieces[file + "2"] = { color: "white", type: "pawn" };
        pieces[file + "7"] = { color: "black", type: "pawn" };
        pieces[file + "8"] = { color: "black", type: BACK_RANK[i] };
    });
    return pieces;
}
