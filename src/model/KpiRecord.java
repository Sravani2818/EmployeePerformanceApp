package model;

public class KpiRecord {
    private String empId;
    private String metric;
    private double value;
    private double weight;

    public KpiRecord(String empId, String metric, double value, double weight) {
        this.empId = empId;
        this.metric = metric;
        this.value = value;
        this.weight = weight;
    }

    public String getEmpId()  { return empId; }
    public String getMetric() { return metric; }   
    public double getValue()  { return value; }
    public double getWeight() { return weight; }
}
