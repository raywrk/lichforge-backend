package lichforge.services.launcher;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Nomes que no AzerothCore vêm dos arquivos DBC (não estão no banco): raças, classes, zonas,
 * pontos de conquista e feitiços. Ficam em src/main/resources/launcher/*.json, gerados a partir
 * dos DBC do servidor. Se o servidor ganhar DBC novos (ex.: raças customizadas), gere de novo.
 */
@Slf4j
@Component
public class LauncherGameData {

    public record Zone(String n, int p, int m) {}

    private final Map<Integer, String> races;
    private final Map<Integer, String> classes;
    private final Map<Integer, Zone> zones;
    private final Map<Integer, Integer> achievementPoints;
    private final Map<Integer, List<String>> spells;

    public LauncherGameData(ObjectMapper mapper) {
        this.races = read(mapper, "races.json", new TypeReference<>() {});
        this.classes = read(mapper, "classes.json", new TypeReference<>() {});
        this.zones = read(mapper, "zones.json", new TypeReference<>() {});
        this.achievementPoints = read(mapper, "achievement-points.json", new TypeReference<>() {});
        this.spells = read(mapper, "spells.json", new TypeReference<>() {});
        log.info("Launcher: {} raças, {} classes, {} zonas, {} conquistas, {} feitiços carregados",
                races.size(), classes.size(), zones.size(), achievementPoints.size(), spells.size());
    }

    private static <T> Map<Integer, T> read(ObjectMapper mapper, String file, TypeReference<Map<Integer, T>> type) {
        try (InputStream in = new ClassPathResource("launcher/" + file).getInputStream()) {
            return Collections.unmodifiableMap(mapper.readValue(in, type));
        } catch (Exception e) {
            log.error("Launcher: não foi possível ler launcher/{}", file, e);
            return Map.of();
        }
    }

    public String race(Integer id) { return id == null ? "" : races.getOrDefault(id, ""); }
    public String className(Integer id) { return id == null ? "" : classes.getOrDefault(id, ""); }
    public String zone(Integer id) {
        Zone z = id == null ? null : zones.get(id);
        return z == null ? "" : z.n();
    }
    public int achievementPoints(Integer id) { return id == null ? 0 : achievementPoints.getOrDefault(id, 0); }

    public Map<Integer, String> races() { return races; }
    public Map<Integer, String> classes() { return classes; }
    public Map<Integer, Zone> zones() { return zones; }
    public Map<Integer, List<String>> spells() { return spells; }
}
