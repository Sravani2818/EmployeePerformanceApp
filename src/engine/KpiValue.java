package engine;

// Simple formulas to convert actual performance into 0-1 value
public class KpiValue {

    // Generic formula: value = actual / target  (0 to 1)
    public static double valueFromRatio(double actual, double target) {
        if (target <= 0) return 0.0;
        double v = actual / target;
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        return v;
    }

    // Attendance value = presentDays / workingDays
    public static double attendance(int presentDays, int workingDays) {
        return valueFromRatio(presentDays, workingDays);
    }

    // Sales growth value = actualSales / targetSales
    public static double sales(double actualSales, double targetSales) {
        return valueFromRatio(actualSales, targetSales);
    }

    // CSAT value = surveyScore / maxScore
    public static double csat(double score, double maxScore) {
        return valueFromRatio(score, maxScore);
    }
}
