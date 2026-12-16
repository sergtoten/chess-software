const BACK_RANK = ["rook", "knight", "bishop", "queen", "king", "bishop", "knight", "rook"];
const FILES = "abcdefgh";
const PROMOTIONS = { q: "queen", r: "rook", b: "bishop", n: "knight" };
const LETTERS = { king: "K", queen: "Q", rook: "R", bishop: "B", knight: "N", pawn: "" };

export function initialPieces() {
    const pieces = {};
    FILES.split("").forEach((file, index) => {
        pieces[file + 1] = { color: "white", type: BACK_RANK[index] };
        pieces[file + 2] = { color: "white", type: "pawn" };
        pieces[file + 7] = { color: "black", type: "pawn" };
        pieces[file + 8] = { color: "black", type: BACK_RANK[index] };
    });
    return pieces;
}

/**
 * Reconstruye todas las posiciones de una partida a partir de sus jugadas en formato UCI
 * ("e2e4", "e7e8q"). Las jugadas ya las validó el backend, así que aquí solo se mueven piezas.
 * steps[0] es la posición inicial; steps[n] la posición tras la jugada n.
 */
export function replay(moves) {
    const steps = [{ pieces: initialPieces(), move: null, label: null }];
    for (const move of moves) {
        const previous = steps.at(-1).pieces;
        steps.push(applyMove(previous, move));
    }
    return steps;
}

function applyMove(previous, move) {
    const pieces = { ...previous };
    const from = move.slice(0, 2);
    const to = move.slice(2, 4);
    const piece = pieces[from];
    if (!piece) return { pieces: previous, move, label: move };
    const enPassant = piece.type === "pawn" && from[0] !== to[0] && !pieces[to];
    const captured = Boolean(pieces[to]) || enPassant;
    const castle = piece.type === "king" && Math.abs(FILES.indexOf(from[0]) - FILES.indexOf(to[0])) === 2
        ? (to[0] === "g" ? "short" : "long") : null;
    const promotion = PROMOTIONS[move[4]] ?? null;

    delete pieces[from];
    if (enPassant) delete pieces[to[0] + from[1]];
    if (castle) moveRook(pieces, from[1], castle);
    pieces[to] = promotion ? { color: piece.color, type: promotion } : piece;
    return { pieces, move, label: labelOf(piece, from, to, captured, castle, promotion) };
}

function moveRook(pieces, rank, castle) {
    const [rookFrom, rookTo] = castle === "short" ? ["h", "f"] : ["a", "d"];
    pieces[rookTo + rank] = pieces[rookFrom + rank];
    delete pieces[rookFrom + rank];
}

function labelOf(piece, from, to, captured, castle, promotion) {
    if (castle) return castle === "short" ? "O-O" : "O-O-O";
    const origin = piece.type === "pawn" && captured ? from[0] : LETTERS[piece.type];
    return origin + (captured ? "x" : "") + to + (promotion ? "=" + LETTERS[promotion] : "");
}
