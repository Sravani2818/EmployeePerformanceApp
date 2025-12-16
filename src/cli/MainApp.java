package cli;

import engine.PerformanceEvaluator;

import java.util.Scanner;

public class MainApp {
    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        PerformanceEvaluator pe = new PerformanceEvaluator();
        boolean loaded = false;
        boolean evaluated = false;

        System.out.println("=== Employee Performance & Bonus Engine ===");
        System.out.println("Commands: load, evaluate, top <N>, bonus, export, quit");
        System.out.print("> ");

        while (true) {
            String cmd = sc.nextLine().trim().toLowerCase();

            if (cmd.equals("load")) {
                try {
                    pe.load("data/employees.csv", "data/kpi.csv");
                    loaded = true;
                    evaluated = false;
                    System.out.println("Loaded employees and KPI records.");
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }

            } else if (cmd.equals("evaluate")) {
                if (!loaded) {
                    System.out.println("Load data first using 'load'.");
                } else {
                    try {
                        pe.evaluateAll();
                        evaluated = true;
                        System.out.println("Evaluation complete (department-wise normalization done).");
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }

            } else if (cmd.startsWith("top")) {
                if (!evaluated) {
                    System.out.println("Run 'evaluate' first.");
                } else {
                    try {
                        String[] parts = cmd.split("\\s+");
                        int n = Integer.parseInt(parts[1]);
                        pe.printTopN(n);
                    } catch (Exception e) {
                        System.out.println("Usage: top <N>");
                    }
                }

            } else if (cmd.equals("bonus")) {
                if (!evaluated) {
                    System.out.println("Run 'evaluate' first.");
                } else {
                    pe.printBonusEligible();
                }

            } else if (cmd.equals("export")) {
                if (!evaluated) {
                    System.out.println("Run 'evaluate' first.");
                } else {
                    try {
                        pe.exportRatings("ratings.csv");
                        pe.exportBonus("bonus_list.csv", 0.2);
                        pe.exportPromotions("promotion_candidates.txt", 0.8);
                        pe.exportDeptSummary("dept_summary.csv");
                        System.out.println("Exported: ratings.csv, bonus_list.csv, promotion_candidates.txt, dept_summary.csv");
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }

            } else if (cmd.equals("quit")) {
                System.out.println("Goodbye!");
                break;

            } else if (cmd.isEmpty()) {
                // ignore empty enter
            } else {
                System.out.println("Commands: load, evaluate, top <N>, bonus, export, quit");
            }

            System.out.print("> ");
        }

        sc.close();
    }
}
