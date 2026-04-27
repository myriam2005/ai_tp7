package ucs;

import java.io.*;
import java.util.*;

/**
 * Graphe orienté pondéré représenté par liste d'adjacence.
 * Supporte le chargement depuis des fichiers CSV (Extension B).
 */
public class Graphe {

    // liste d'adjacence : ville → liste d'arêtes sortantes
    private final Map<String, List<Edge>> adjacence = new LinkedHashMap<>();
    // coordonnées GPS pour Haversine (Extension A)
    private final Map<String, double[]>   positions  = new HashMap<>();

    // ── Construction manuelle ─────────────────────────────────────────────

    public void ajouterVille(String ville) {
        adjacence.putIfAbsent(ville, new ArrayList<>());
    }

    public void ajouterArete(String source, String dest, double poids) {
        ajouterVille(source);
        ajouterVille(dest);
        adjacence.get(source).add(new Edge(source, dest, poids));
    }

    public void ajouterPosition(String ville, double lat, double lon) {
        positions.put(ville, new double[]{lat, lon});
    }

    // ── Chargement CSV (Extension B) ─────────────────────────────────────

    /**
     * Charge les villes et leurs coordonnées GPS depuis villes_positions.csv.
     * Format attendu : city,lat,lon  (première ligne = en-tête)
     */
    public void chargerPositions(String cheminCsv) throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader(cheminCsv))) {
            String ligne = br.readLine(); // skip header
            while ((ligne = br.readLine()) != null) {
                ligne = ligne.trim();
                if (ligne.isEmpty()) continue;
                String[] parts = ligne.split(",");
                if (parts.length < 3) continue;
                String ville = parts[0].trim();
                try {
                    double lat = Double.parseDouble(parts[1].trim());
                    double lon = Double.parseDouble(parts[2].trim());
                    ajouterVille(ville);
                    ajouterPosition(ville, lat, lon);
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    /**
     * Charge les arêtes depuis distances.csv.
     * Format attendu : from,to,distance  (première ligne = en-tête)
     */
    public void chargerAretes(String cheminCsv) throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader(cheminCsv))) {
            String ligne = br.readLine(); // skip header
            while ((ligne = br.readLine()) != null) {
                ligne = ligne.trim();
                if (ligne.isEmpty()) continue;
                String[] parts = ligne.split(",");
                if (parts.length < 3) continue;
                String src  = parts[0].trim();
                String dest = parts[1].trim();
                try {
                    double poids = Double.parseDouble(parts[2].trim());
                    ajouterArete(src, dest, poids);
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    // ── Heuristique Haversine (Extension A) ──────────────────────────────

    /**
     * Calcule la distance à vol d'oiseau entre deux villes via la formule Haversine.
     * Retourne -1 si les coordonnées sont inconnues.
     */
    public double haversine(String villeA, String villeB) {
        double[] a = positions.get(villeA);
        double[] b = positions.get(villeB);
        if (a == null || b == null) return -1;

        final double R = 6371.0; // rayon terrestre en km
        double dLat = Math.toRadians(b[0] - a[0]);
        double dLon = Math.toRadians(b[1] - a[1]);
        double sin1 = Math.sin(dLat / 2);
        double sin2 = Math.sin(dLon / 2);
        double h = sin1 * sin1 + Math.cos(Math.toRadians(a[0]))
                                * Math.cos(Math.toRadians(b[0]))
                                * sin2 * sin2;
        return 2 * R * Math.asin(Math.sqrt(h));
    }

    /**
     * Retourne un HeuristicProvider basé sur Haversine vers la destination donnée.
     */
    public HeuristicProvider haversineProvider(String destination) {
        return ville -> {
            double d = haversine(ville, destination);
            return d < 0 ? 0 : d;
        };
    }

    // ── Accesseurs ────────────────────────────────────────────────────────

    public List<Edge> getVoisins(String ville) {
        return adjacence.getOrDefault(ville, Collections.emptyList());
    }

    public Set<String> getVilles() {
        return adjacence.keySet();
    }

    public boolean contientVille(String ville) {
        return adjacence.containsKey(ville);
    }

    public Map<String, double[]> getPositions() {
        return Collections.unmodifiableMap(positions);
    }

    /** Retourne une copie du graphe avec les villes du TP original uniquement. */
    public static Graphe creerGrapheTP() {
        Graphe g = new Graphe();
        // Arêtes du TP (non orientées → bidirectionnelles)
        g.ajouterArete("Tunis",    "Sousse",   140);
        g.ajouterArete("Sousse",   "Tunis",    140);
        g.ajouterArete("Tunis",    "Kairouan", 160);
        g.ajouterArete("Kairouan", "Tunis",    160);
        g.ajouterArete("Sousse",   "Kairouan",  90);
        g.ajouterArete("Kairouan", "Sousse",    90);
        g.ajouterArete("Sousse",   "Sfax",     130);
        g.ajouterArete("Sfax",     "Sousse",   130);
        g.ajouterArete("Kairouan", "Gafsa",    200);
        g.ajouterArete("Gafsa",    "Kairouan", 200);
        g.ajouterArete("Sfax",     "Gafsa",    150);
        g.ajouterArete("Gafsa",    "Sfax",     150);
        g.ajouterArete("Gafsa",    "Tozeur",    90);
        g.ajouterArete("Tozeur",   "Gafsa",     90);
        return g;
    }

    /** Graphe du TP + Extension Q4 (Gabès + El Kef). */
    public static Graphe creerGrapheExtension() {
        Graphe g = creerGrapheTP();
        // Gabès
        g.ajouterArete("Sfax",   "Gabes",  75);
        g.ajouterArete("Gabes",  "Sfax",   75);
        g.ajouterArete("Gabes",  "Gafsa", 130);
        g.ajouterArete("Gafsa",  "Gabes", 130);
        // El Kef
        g.ajouterArete("Tunis",    "ElKef",    170);
        g.ajouterArete("ElKef",    "Tunis",    170);
        g.ajouterArete("ElKef",    "Kairouan", 110);
        g.ajouterArete("Kairouan", "ElKef",    110);
        return g;
    }
}