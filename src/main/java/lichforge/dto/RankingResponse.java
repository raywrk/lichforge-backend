package lichforge.dto;

import java.util.List;

/**
 * Um ranking pronto para o site. updatedAt é quando a lista foi lida do banco (epoch ms):
 * as listas ficam em memória por alguns minutos, então várias visitas recebem a mesma.
 */
public record RankingResponse(String type, long updatedAt, List<?> entries) {

    /** Personagem como aparece nas listas (race e class são os números do jogo). */
    public record Player(String name, int race, int playerClass, int level) {}

    /** Arena: o time, a pontuação da temporada e quem joga nele. */
    public record ArenaEntry(int position, String team, int rating, int games, int wins,
                             List<ArenaMember> members) {}

    public record ArenaMember(String name, int race, int playerClass, int personalRating) {}

    /** Abates honrosos de cada personagem. */
    public record KillsEntry(int position, Player player, long kills, String guild) {}

    /** Guilda: soma dos abates dos membros, quantos são e o líder. */
    public record GuildEntry(int position, String guild, String leader, int leaderRace,
                             int members, long kills) {}
}
