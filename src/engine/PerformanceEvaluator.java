package engine;

import model.*;
import exceptions.*;

import java.io.PrintWriter;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

public class PerformanceEvaluator {

    private Map<String, Employee> employees = new HashMap<>();
    private Map<String, List<KpiRecord>> empKpis = new HashMap<>();

    // department stats for normalization
    private Map<String, Double> deptMean = new HashMap<>();
    private Map<String, Double> deptStd  = new HashMap<>();

    // scores
    private Map<Employee, Double> rawScores   = new LinkedHashMap<>();
    private Map<Employee, Double> finalScores = new LinkedHashMap<>();

    // ---------- load ----------
    public void load(String empCsv, String kpiCsv) throws Exception {
        loadEmployees(empCsv);
        loadKpis(kpiCsv);
        computeDeptStats();
    }

    private void loadEmployees(String path) throws Exception {
        List<String> lines = Files.readAllLines(Paths.get(path));
        for (int i = 1; i < lines.size(); i++) {
            String[] p = lines.get(i).split(",");
            Employee e = new Employee(
                    p[0].trim(), // empId
                    p[1].trim(), // dept
                    p[2].trim()  // level
            );
            employees.put(e.getId(), e);
        }
    }

    // empId,metric,value,weight
    private void loadKpis(String path) throws Exception {
        List<String> lines = Files.readAllLines(Paths.get(path));
        for (int i = 1; i < lines.size(); i++) {
            String[] p = lines.get(i).split(",");
            KpiRecord k = new KpiRecord(
                    p[0].trim(),
                    p[1].trim(),
                    Double.parseDouble(p[2].trim()), // value
                    Double.parseDouble(p[3].trim())  // weight
            );
            empKpis.computeIfAbsent(k.getEmpId(), x -> new ArrayList<>())
                   .add(k);
        }
    }

    // ---------- evaluation ----------
    public void evaluateAll() throws Exception {
        rawScores.clear();
        finalScores.clear();
        for (Employee e : employees.values()) {
            double raw  = computeRawScore(e);   // weighted average
            rawScores.put(e, raw);
            double norm = normalize(e, raw);    // z-score
            finalScores.put(e, norm);
        }
    }

    // rawScore = Σ(value * weight) / Σ(weight)
    private double computeRawScore(Employee e) throws Exception {
        List<KpiRecord> list = empKpis.get(e.getId());
        if (list == null || list.isEmpty()) {
            throw new MissingKpiException("No KPI for " + e.getId());
        }

        double sum  = 0.0; // Σ(v*w)
        double wsum = 0.0; // Σ(w)

        for (KpiRecord k : list) {
            double v = k.getValue();
            double w = k.getWeight();
            if (w < 0) {
                throw new InvalidKpiWeightException(
                        "Negative KPI weight for " + k.getEmpId());
            }
            sum  += v * w;
            wsum += w;
        }
        return (wsum == 0.0) ? 0.0 : sum / wsum;
    }

    // normScore = (rawScore - meanDept) / stdDept
    private double normalize(Employee e, double raw) {
        String dept = e.getDept();
        double mean = deptMean.getOrDefault(dept, raw);
        double std  = deptStd.getOrDefault(dept, 1.0);
        if (std == 0.0) std = 1.0;
        return (raw - mean) / std;
    }

    // Dept mean & std from raw scores
    private void computeDeptStats() {
        Map<String, List<Double>> byDept = new HashMap<>();

        // 1) rawScore per employee per dept
        empKpis.forEach((id, list) -> {
            Employee e = employees.get(id);
            if (e != null) {
                double sum  = 0.0;
                double wsum = 0.0;
                for (KpiRecord k : list) {
                    sum  += k.getValue() * k.getWeight();
                    wsum += k.getWeight();
                }
                double score = (wsum == 0.0) ? 0.0 : sum / wsum;
                byDept.computeIfAbsent(e.getDept(), d -> new ArrayList<>())
                      .add(score);
            }
        });

        // 2) mean, std per dept
        for (Map.Entry<String, List<Double>> en : byDept.entrySet()) {
            List<Double> vals = en.getValue();
            double mean = vals.stream()
                              .mapToDouble(x -> x)
                              .average().orElse(0.0);
            double var  = vals.stream()
                              .mapToDouble(x -> (x - mean) * (x - mean))
                              .average().orElse(0.0);
            deptMean.put(en.getKey(), mean);
            deptStd.put(en.getKey(), Math.sqrt(var));
        }
    }

    // ---------- grading helpers ----------
    public String getGrade(double normScore) {
        if (normScore >= 0.8)  return "A - Outstanding";
        if (normScore >= 0.2)  return "B - Exceeds";
        if (normScore >= -0.5) return "C - Meets";
        return "D - Needs Improvement";
    }

    public boolean isBonus(double normScore) {
        return normScore >= 0.2;
    }

    public boolean isPromotion(double normScore) {
        return normScore >= 0.8;
    }

    // ---------- console helpers ----------
    public void printTopN(int n) {
        int rank = 1;
        for (Map.Entry<Employee, Double> e : topN(n)) {
            Employee emp = e.getKey();
            double norm  = e.getValue();
            double raw   = rawScores.getOrDefault(emp, norm);
            String grade = getGrade(norm);
            String bonus = isBonus(norm) ? "YES" : "NO";
            String promo = isPromotion(norm) ? "YES" : "NO";
            System.out.printf(
                    "%d,%s,%s,%.2f,%.2f,%s,%s,%s%n",
                    rank++,
                    emp.getDept(),
                    emp.getId(),
                    raw,
                    norm,
                    grade,
                    bonus,
                    promo
            );
        }
    }

    public void printBonusEligible() {
        List<Map.Entry<Employee, Double>> list = topN(finalScores.size());
        long count = list.stream()
                         .filter(e -> isBonus(e.getValue()))
                         .count();
        System.out.println("BONUS ELIGIBLE (" + count + "):");
        for (Map.Entry<Employee, Double> e : list) {
            if (!isBonus(e.getValue())) continue;
            Employee emp = e.getKey();
            double norm  = e.getValue();
            double raw   = rawScores.getOrDefault(emp, norm);
            String grade = getGrade(norm);
            System.out.printf(
                    "ID:%s | Dept:%s | Raw:%.1f | Norm:%.2f | Grade:%s%n",
                    emp.getId(), emp.getDept(), raw, norm, grade
            );
        }
    }

    public void printDeptAverages() {
        System.out.println("DEPARTMENT AVERAGES:");
        if (finalScores.isEmpty()) {
            System.out.println("(no scores – run 'evaluate' first)");
            return;
        }

        Map<String, Double> sumMap    = new HashMap<>();
        Map<String, Integer> countMap = new HashMap<>();

        for (Map.Entry<Employee, Double> e : finalScores.entrySet()) {
            String dept = e.getKey().getDept();
            double score = e.getValue(); // normalized
            sumMap.merge(dept, score, Double::sum);
            countMap.merge(dept, 1, Integer::sum);
        }

        for (String dept : sumMap.keySet()) {
            double total = sumMap.get(dept);
            int cnt      = countMap.get(dept);
            double avg   = total / cnt;
            System.out.printf("%s: %.2f%n", dept, avg);
        }
    }

    // ---------- exports ----------
    public void exportRatings(String path) throws Exception {
        try (PrintWriter pw =
                     new PrintWriter(Files.newBufferedWriter(Paths.get(path)))) {
            pw.println("empId,dept,level,rawScore,normScore,grade,bonus,promotion");
            for (Map.Entry<Employee, Double> e : finalScores.entrySet()) {
                Employee emp = e.getKey();
                double norm  = e.getValue();
                double raw   = rawScores.getOrDefault(emp, norm);
                String grade = getGrade(norm);
                String bonus = isBonus(norm) ? "YES" : "NO";
                String promo = isPromotion(norm) ? "YES" : "NO";
                pw.printf(
                        "%s,%s,%s,%.2f,%.2f,%s,%s,%s%n",
                        emp.getId(), emp.getDept(), emp.getLevel(),
                        raw, norm, grade, bonus, promo
                );
            }
        }
    }

    public void exportBonus(String path, double threshold) throws Exception {
        try (PrintWriter pw =
                     new PrintWriter(Files.newBufferedWriter(Paths.get(path)))) {
            pw.println("empId,dept,rawScore,normScore,grade");
            for (Map.Entry<Employee, Double> e : finalScores.entrySet()) {
                if (e.getValue() < threshold) continue;
                Employee emp = e.getKey();
                double norm  = e.getValue();
                double raw   = rawScores.getOrDefault(emp, norm);
                String grade = getGrade(norm);
                pw.printf(
                        "%s,%s,%.2f,%.2f,%s%n",
                        emp.getId(), emp.getDept(), raw, norm, grade
                );
            }
        }
    }

    public void exportPromotions(String path, double threshold) throws Exception {
        try (PrintWriter pw =
                     new PrintWriter(Files.newBufferedWriter(Paths.get(path)))) {
            for (Map.Entry<Employee, Double> e : finalScores.entrySet()) {
                if (e.getValue() >= threshold) {
                    pw.println(e.getKey().getId());
                }
            }
        }
    }

    // >>> avgScore completely removed <<<
    public void exportDeptSummary(String path) throws Exception {
        try (PrintWriter pw =
                     new PrintWriter(Files.newBufferedWriter(Paths.get(path)))) {
            pw.println("dept,empCount");
            Map<String, Long> cnt = finalScores.keySet().stream()
                    .collect(Collectors.groupingBy(
                            Employee::getDept,
                            Collectors.counting()));
            for (String d : cnt.keySet()) {
                pw.printf("%s,%d%n", d, cnt.get(d));
            }
        }
    }

    public List<Map.Entry<Employee, Double>> topN(int n) {
        return finalScores.entrySet().stream()
                .sorted(Map.Entry.<Employee, Double>comparingByValue()
                        .reversed())
                .limit(n)
                .toList();
    }
}
