
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExperimentRunner {

    private static final class Scenario {
        final String start, goal;
        Scenario(String s, String g) { start=s; goal=g; }
    }

    private static final List<Scenario> SCENARIOS = List.of(
        new Scenario("Tunis",             "Tozeur"),
        new Scenario("Tunis",             "Sfax"),
        new Scenario("Nabeul",            "Gafsa"),
        new Scenario("Bizerte",           "Borj_El_Khadhra"),
        new Scenario("Djerba_Houmt_Souk", "Tozeur")
    );

    public static void main(String[] args) throws Exception {
        Map<String, CityData> cityMap = new LinkedHashMap<>();
        Graph graph = new Graph();
        DataLoader.loadAll(cityMap, graph);

        String start = args.length > 0 ? args[0] : "Tunis";
        String goal  = args.length > 1 ? args[1] : "Tozeur";

        System.out.println("=== TP7 — A* Search ===\n");
        System.out.println("--- Trace A* : " + start + " → " + goal + " ---");
        AStar.runWithTrace(graph, cityMap, start, goal);

        System.out.println("\n=== Comparaison BFS / DFS / UCS / Best-First / A* ===");
        SearchResult bfs = BFS.run(graph, start, goal);
        SearchResult dfs = DFS.run(graph, start, goal);
        SearchResult ucs = UCS.run(graph, start, goal);
        SearchResult bf  = BestFirst.run(graph, cityMap, start, goal);
        SearchResult astar = AStar.run(graph, cityMap, start, goal);
        printLine("BFS",        bfs);
        printLine("DFS",        dfs);
        printLine("UCS",        ucs);
        printLine("Best-First", bf);
        printLine("A*",         astar);

        System.out.println("\n=== Test heuristique h(Gafsa)=500 ===");
        Map<String, Integer> badH = new LinkedHashMap<>();
        badH.put("Gafsa", 500);
        SearchResult astarBad = AStar.run(graph, cityMap, start, goal, badH);
        printLine("A* (h_Gafsa=500)", astarBad);

        System.out.println("\n=== Résumé multi-scénarios ===");
        for (Scenario s : SCENARIOS) {
            SearchResult u = UCS.run(graph, s.start, s.goal);
            SearchResult a = AStar.run(graph, cityMap, s.start, s.goal);
            if (u==null||a==null) { System.out.println(s.start+"->"+s.goal+" NO_PATH"); continue; }
            System.out.printf("%-30s | UCS=%3d km/%2d noeuds | A*=%3d km/%2d noeuds | ecart=%d km%n",
                s.start+"->"+s.goal,
                u.totalCost, u.nodesExplored,
                a.totalCost, a.nodesExplored,
                a.totalCost - u.totalCost);
        }
    }

    private static void printLine(String name, SearchResult r) {
        if (r == null) { System.out.printf("%-15s | NO_PATH%n", name); return; }
        System.out.printf("%-15s | cout=%4d km | noeuds=%3d | temps=%d ms | chemin=%s%n",
            name, r.totalCost, r.nodesExplored, r.timeMs,
            String.join("->", r.path));
    }
}
