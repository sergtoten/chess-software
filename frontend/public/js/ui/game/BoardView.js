const GLYPHS = { king: "♚", queen: "♛", rook: "♜", bishop: "♝", knight: "♞", pawn: "♟" };
const TEXT_STYLE = "︎";

export class BoardView {
    constructor(element, onSquareClick) {
        this.element = element;
        element.addEventListener("click", event => {
            const square = event.target.closest("[data-square]");
            if (square) onSquareClick(square.dataset.square);
        });
    }

    render(pieces, lastMove, orientation, selected, targets = [], checked = null) {
        const files = orientation === "black" ? "hgfedcba" : "abcdefgh";
        const ranks = orientation === "black" ? "12345678" : "87654321";
        const highlighted = lastMove ? [lastMove.slice(0, 2), lastMove.slice(2, 4)] : [];

        this.element.replaceChildren();
        for (const rank of ranks) {
            for (const file of files) {
                const name = file + rank;
                const cell = document.createElement("div");
                cell.dataset.square = name;
                cell.className = "square " + (isLight(file, rank) ? "light" : "dark");
                if (highlighted.includes(name)) cell.classList.add("last-move");
                if (name === checked) cell.classList.add("check");
                if (name === selected) cell.classList.add("selected");

                const piece = pieces[name];
                if (targets.includes(name)) cell.classList.add(piece ? "capture" : "hint");
                if (piece) {
                    const glyph = document.createElement("span");
                    glyph.className = "piece " + piece.color;
                    glyph.textContent = GLYPHS[piece.type] + TEXT_STYLE;
                    cell.append(glyph);
                }
                if (file === files[0]) cell.append(label("rank", rank));
                if (rank === ranks[7]) cell.append(label("file", file));
                this.element.append(cell);
            }
        }
    }
}

function isLight(file, rank) {
    return ("abcdefgh".indexOf(file) + Number(rank)) % 2 === 0;
}

function label(kind, text) {
    const span = document.createElement("span");
    span.className = "coord " + kind;
    span.textContent = text;
    return span;
}
