package engine;

import java.util.HashMap;
import java.util.Map;

// Turns simple priority numbers into weights that add up to 1.0
public class KpiWeight {

    // Input: metric -> priority (1..5)
    // Output: metric -> weight (0..1, sum = 1)
    public static Map<String, Double> toWeights(Map<String, Integer> priority) {
        Map<String, Double> weights = new HashMap<>();

        int total = 0;
        for (int p : priority.values()) {
            total += p;
        }
        if (total == 0) return weights;

        for (Map.Entry<String, Integer> e : priority.entrySet()) {
            double w = (double) e.getValue() / total; // weight = p / total
            weights.put(e.getKey(), w);
        }
        return weights;
    }

    // Example “head” decision for Sales dept
    public static Map<String, Double> defaultSales() {
        Map<String, Integer> pr = new HashMap<>();
        pr.put("SalesGrowth", 5);          // highest importance
        pr.put("CustomerSatisfaction", 3); // medium
        pr.put("Attendance", 2);           // supportive
        return toWeights(pr);              // gives 0.5, 0.3, 0.2
    }
}
