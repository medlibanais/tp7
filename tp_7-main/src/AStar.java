import java.util.*;

/**
 * A* Search — f(n) = g(n) + h(n)
 * g(n) : coût réel parcouru depuis le départ
 * h(n) : heuristique Haversine (distance à vol d'oiseau vers le but)
 * Optimal si h est admissible.
 */
public class AStar {

    private AStar() {}

    public static SearchResult run(Graph graph, Map<String, CityData> cityMap,
                                   String start, String goal) {
        return run(graph, cityMap, start, goal, null);
    }

    public static SearchResult run(Graph graph, Map<String, CityData> cityMap,
                                   String start, String goal,
                                   Map<String, Integer> heuristicOverrides) {
        PriorityQueue<SearchNode> open = new PriorityQueue<>(
            Comparator.comparingInt(n ->
                n.gCost + heuristic(n.city, goal, cityMap, heuristicOverrides))
        );
        Set<String>          closed = new HashSet<>();
        Map<String, Integer> bestG  = new HashMap<>();
        List<String>         explorationOrder = new ArrayList<>();

        long t0 = System.currentTimeMillis();
        open.add(new SearchNode(start, null, 0));
        bestG.put(start, 0);

        while (!open.isEmpty()) {
            SearchNode current = open.poll();
            if (closed.contains(current.city)) continue;
            closed.add(current.city);
            explorationOrder.add(current.city);

            if (current.city.equals(goal)) {
                LinkedList<String> path = new LinkedList<>();
                for (SearchNode n = current; n != null; n = n.parent)
                    path.addFirst(n.city);
                return new SearchResult(path, current.gCost, closed.size(),
                    System.currentTimeMillis() - t0, explorationOrder);
            }

            for (Edge edge : graph.neighbors(current.city)) {
                if (closed.contains(edge.dest)) continue;
                int gNew = current.gCost + edge.cost;
                if (gNew < bestG.getOrDefault(edge.dest, Integer.MAX_VALUE)) {
                    bestG.put(edge.dest, gNew);
                    open.add(new SearchNode(edge.dest, current, gNew));
                }
            }
        }
        return null;
    }

    // Trace console — Tâche 3 du TP
    public static SearchResult runWithTrace(Graph graph, Map<String, CityData> cityMap,
                                            String start, String goal) {
        PriorityQueue<SearchNode> open = new PriorityQueue<>(
            Comparator.comparingInt(n -> n.gCost + heuristic(n.city, goal, cityMap, null))
        );
        Set<String>          closed = new HashSet<>();
        Map<String, Integer> bestG  = new HashMap<>();
        List<String>         explorationOrder = new ArrayList<>();

        long t0 = System.currentTimeMillis();
        open.add(new SearchNode(start, null, 0));
        bestG.put(start, 0);
        int iter = 0;

        while (!open.isEmpty()) {
            iter++;
            SearchNode current = open.poll();
            if (closed.contains(current.city)) continue;
            closed.add(current.city);
            explorationOrder.add(current.city);

            int g = current.gCost;
            int h = heuristic(current.city, goal, cityMap, null);
            System.out.println("=== Itération " + iter + " ===");
            System.out.printf("Nœud courant : %-25s | g=%-6d h=%-6d f=%d%n",
                current.city, g, h, g + h);

            List<SearchNode> snap = new ArrayList<>(open);
            snap.sort(Comparator.comparingInt(n -> n.gCost + heuristic(n.city, goal, cityMap, null)));
            StringBuilder sb = new StringBuilder("[");
            for (SearchNode sn : snap) {
                sb.append(sn.city).append("(f=")
                  .append(sn.gCost + heuristic(sn.city, goal, cityMap, null))
                  .append(") ");
            }
            if (sb.length() > 1) sb.setLength(sb.length() - 1);
            sb.append("]");
            System.out.println("Open list  : " + sb);
            System.out.println("Closed list: " + closed);
            System.out.println();

            if (current.city.equals(goal)) {
                LinkedList<String> path = new LinkedList<>();
                for (SearchNode n = current; n != null; n = n.parent)
                    path.addFirst(n.city);
                SearchResult res = new SearchResult(path, current.gCost, closed.size(),
                    System.currentTimeMillis() - t0, explorationOrder);
                System.out.println("=== RÉSULTAT ===");
                System.out.println("Chemin optimal   : " + String.join(" → ", res.path));
                System.out.println("Coût total       : " + res.totalCost + " km");
                System.out.println("Nœuds développés : " + res.nodesExplored);
                System.out.println("Temps            : " + res.timeMs + " ms");
                return res;
            }

            for (Edge edge : graph.neighbors(current.city)) {
                if (closed.contains(edge.dest)) continue;
                int gNew = current.gCost + edge.cost;
                if (gNew < bestG.getOrDefault(edge.dest, Integer.MAX_VALUE)) {
                    bestG.put(edge.dest, gNew);
                    open.add(new SearchNode(edge.dest, current, gNew));
                }
            }
        }
        return null;
    }

    static int heuristic(String city, String goal, Map<String, CityData> cityMap,
                         Map<String, Integer> overrides) {
        if (city.equals(goal)) return 0;
        if (overrides != null && overrides.containsKey(city))
            return Math.max(0, overrides.get(city));
        CityData a = cityMap.get(city), b = cityMap.get(goal);
        if (a == null || b == null) return 0;
        return (int) Math.round(haversineKm(a.lat, a.lon, b.lat, b.lon));
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0, dLat = Math.toRadians(lat2-lat1), dLon = Math.toRadians(lon2-lon1);
        double a = Math.sin(dLat/2)*Math.sin(dLat/2)
            + Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon/2)*Math.sin(dLon/2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
    }
}