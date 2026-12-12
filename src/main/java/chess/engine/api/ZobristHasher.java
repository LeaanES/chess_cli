package chess.engine.api;

import chess.Board;
import chess.model.Color;
import chess.model.Position;
import chess.pieces.Piece;

import java.util.Random;

/**
 * ZobristHasher: mengubah satu posisi papan menjadi satu angka 64-bit (hash).
 *
 * Cara kerja:
 *  - Setiap kombinasi (jenis bidak, warna, petak) punya satu angka acak tetap.
 *  - Hash posisi = XOR dari angka semua bidak di papan
 *                  XOR angka giliran (jika giliran Hitam)
 *                  XOR angka hak rokade
 *                  XOR angka file en passant (jika ada).
 *
 * Seed dibuat tetap supaya hash konsisten di setiap run (penting untuk unit test).
 *
 * CATATAN ADAPTASI: kode ini mengasumsikan API berikut pada kelas kalian.
 * Jika nama method/enum berbeda, cukup ubah bagian bertanda [ADAPTER].
 *   Board : getPiece(int row, int col) -> Piece atau null jika kosong
 *           getCastlingRightsMask()    -> int hak rokade
 *           getEnPassantTarget()       -> Position atau null jika tidak ada
 *   Piece : getType()  -> PieceType {PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING}
 *           getColor() -> Color {WHITE, BLACK}
 */
public final class ZobristHasher {

    private static final long SEED = 20261212L;

    private static final int BOARD_SIZE = 8;
    private static final int SQUARES = BOARD_SIZE * BOARD_SIZE; // 64
    private static final int PIECE_KINDS = 12;                  // 6 jenis x 2 warna

    private static final long[][] PIECE_KEYS = new long[PIECE_KINDS][SQUARES];
    private static final long SIDE_KEY;
    private static final long[] CASTLING_KEYS = new long[16];   // 4 bit hak rokade
    private static final long[] EN_PASSANT_KEYS = new long[BOARD_SIZE];

    // Isi semua tabel sekali saja saat class dimuat.
    static {
        Random random = new Random(SEED);

        for (int piece = 0; piece < PIECE_KINDS; piece++) {
            for (int square = 0; square < SQUARES; square++) {
                PIECE_KEYS[piece][square] = random.nextLong();
            }
        }

        SIDE_KEY = random.nextLong();

        for (int i = 0; i < CASTLING_KEYS.length; i++) {
            CASTLING_KEYS[i] = random.nextLong();
        }

        for (int file = 0; file < EN_PASSANT_KEYS.length; file++) {
            EN_PASSANT_KEYS[file] = random.nextLong();
        }
    }

    /**
     * Menghitung hash Zobrist untuk posisi papan saat ini.
     */
    public long hash(Board board) {
        return hash(board, Color.WHITE);
    }

    /**
     * Menghitung hash Zobrist termasuk giliran yang diberikan.
     */
    public long hash(Board board, Color sideToMove) {
        if (board == null) {
            throw new IllegalArgumentException("Board tidak boleh null");
        }
        if (sideToMove == null) {
            throw new IllegalArgumentException("Side to move tidak boleh null");
        }

        long h = 0L;

        // 1. Bidak di papan
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                Piece piece = board.getPiece(row, col); // [ADAPTER]
                if (piece != null) {
                    h ^= PIECE_KEYS[zobristIndex(piece)][toSquareIndex(row, col)];
                }
            }
        }

        // 2. Giliran main
        if (sideToMove == Color.BLACK) {
            h ^= SIDE_KEY;
        }

        // 3. Hak rokade
        h ^= CASTLING_KEYS[board.getCastlingRightsMask()];

        // 4. En passant
        Position enPassantTarget = board.getEnPassantTarget();
        if (enPassantTarget != null && enPassantTarget.isValid()) {
            h ^= EN_PASSANT_KEYS[enPassantTarget.col()];
        }

        return h;
    }

    /**
     * Indeks bidak 0..11: putih 0..5, hitam 6..11.
     */
    private int zobristIndex(Piece piece) {
        return piece.getType().zobristIndex(piece.getColor());
    }

    /**
     * Koordinat (row, col) menjadi indeks petak 0..63.
     */
    private int toSquareIndex(int row, int col) {
        return row * BOARD_SIZE + col;
    }

}