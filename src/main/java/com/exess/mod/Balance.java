package com.exess.mod;

/** Numeros do mod. Mude aqui para deixar mais facil ou mais dificil. (20 ticks = 1 segundo) */
public final class Balance {
    private Balance() {}

    public static final int CHECK_INTERVAL = 100;

    // Peao
    public static final float PAWN_CHANCE = 0.012f;      // chance por checagem, de noite
    public static final int PAWN_LIFETIME = 2400;        // some sozinho se ninguem olhar
    public static final double PAWN_LOOK_RANGE = 48.0;
    public static final int PAWN_BLIND_TICKS = 100;      // 5 segundos de escuridao
    public static final int PAWN_VANISH_AFTER = 50;      // some no meio da cegueira

    // Rainha (evento iniciado pelo Peao)
    public static final int QUEEN_WAIT_TICKS = 1200;     // 1 minuto de espera
    public static final int QUEEN_WAIT_RANDOM = 1200;    // + ate 1 minuto aleatorio
    public static final int QUEEN_LIFETIME = 1200;       // dura 1 minuto
    public static final double QUEEN_KILL_RADIUS = 3.5;
    public static final int QUEEN_MOVE_MAX = 9;
    public static final int QUEEN_MOVE_INTERVAL = 60;

    // Torre
    public static final int ROOK_DAY = 3;
    public static final int ROOK_WAIT_TICKS = 1200;      // 1 minuto depois de completar os dias
    public static final int ROOK_COOLDOWN = 6000;        // depois que ela mata, espera isso para voltar
    public static final double ROOK_LOOK_RANGE = 9.0;
    public static final int ROOK_MOVE_MAX = 9;
    public static final int ROOK_MOVE_INTERVAL = 50;

    // Bispo
    public static final int BISHOP_DAY = 4;
    public static final float BISHOP_CHANCE = 0.01f;
    public static final int BISHOP_LIFETIME = 4800;
    public static final int BISHOP_COOLDOWN = 3600;
    public static final int BISHOP_MOVE_MAX = 12;

    // Cavalo
    public static final int KNIGHT_DAY = 5;
    public static final float KNIGHT_CHANCE = 0.01f;
    public static final int KNIGHT_LIFETIME = 2400;
    public static final int KNIGHT_COOLDOWN = 3600;
    public static final float KNIGHT_DAMAGE = 8.0f;      // 4 coracoes por golpe

    // Mittens
    public static final int MITTENS_JOIN_DELAY = 1200;   // 1 minuto depois de entrar no mundo
    public static final int MITTENS_FIRST_MIN = 600;     // primeira aparicao: 30 a 90 s depois da mensagem
    public static final int MITTENS_FIRST_RANDOM = 1200;
    public static final int MITTENS_GAP_MIN = 3600;      // depois: de 3 a 8 minutos entre aparicoes
    public static final int MITTENS_GAP_RANDOM = 6000;
    public static final int MITTENS_LIFETIME = 1200;
    public static final int DIG_BLOCKS_FOR_CHANCE = 10;  // blocos quebrados em caverna ate sortear a perseguicao
    public static final float DIG_CHASE_CHANCE = 0.35f;

    // Fase final do Gato (mexe no mundo)
    public static final int CAT_ACTIVE_DAY = 20;
    public static final float CAT_EVENT_CHANCE = 0.10f;
    public static final int HOLE_DEPTH = 48;

    // Radar
    public static final double RADAR_RANGE = 160.0;
}
