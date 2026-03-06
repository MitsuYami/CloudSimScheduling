package metrics;

import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.vms.Vm;

import java.text.DecimalFormat;
import java.util.List;

/**
 * PerformanceMetrics.java
 * Calculates scheduling performance metrics using CloudSim Plus API.
 *
 * Metrics:
 * - Makespan          : time from start to last cloudlet completion
 * - Avg Execution Time: average actual CPU time per cloudlet
 * - Resource Utilization: percentage of total VM capacity used
 */
public class PerformanceMetrics {

    /**
     * Calculates metrics from a list of finished cloudlets.
     * @return double[] { makespan, avgExecTime, resourceUtilization }
     */
    public static double[] calculate(List<Cloudlet> cloudlets, List<Vm> vms) {
        if (cloudlets == null || cloudlets.isEmpty()) return new double[]{0, 0, 0};

        double makespan  = 0;
        double totalExec = 0;
        double totalWork = 0;

        for (Cloudlet c : cloudlets) {
            makespan  = Math.max(makespan, c.getFinishTime());
            totalExec += c.getActualCpuTime();
            totalWork += c.getLength();
        }

        double avgExecTime = totalExec / cloudlets.size();

        // Resource utilization = work done / total available capacity
        double totalCapacity = 0;
        for (Vm vm : vms) totalCapacity += vm.getMips() * makespan;
        double utilization = totalCapacity > 0
                ? Math.min((totalWork / totalCapacity) * 100, 100.0)
                : 0;

        return new double[]{makespan, avgExecTime, utilization};
    }

    /**
     * Prints a formatted summary for a single scheduler run.
     */
    public static void print(String name, double[] metrics, boolean faultEnabled) {
        DecimalFormat df = new DecimalFormat("#.##");
        System.out.println("   ─────────────────────────────────────────");
        System.out.println("   Scheduler      : " + name + (faultEnabled ? " [FT]" : ""));
        System.out.println("   Makespan       : " + df.format(metrics[0]) + " s");
        System.out.println("   Avg Exec Time  : " + df.format(metrics[1]) + " s");
        System.out.println("   Resource Util. : " + df.format(metrics[2]) + " %");
        System.out.println("   ─────────────────────────────────────────\n");
    }

    /**
     * Prints per-cloudlet execution details.
     */
    public static void printDetails(List<Cloudlet> cloudlets) {
        DecimalFormat df = new DecimalFormat("###.##");
        System.out.println("\n========== Cloudlet Execution Details ==========");
        System.out.printf("%-12s %-8s %-10s %-12s %-12s %-10s%n",
                "Cloudlet", "Status", "VM", "Start", "Finish", "CPU Time");
        System.out.println("─".repeat(68));
        for (Cloudlet c : cloudlets) {
            System.out.printf("%-12d %-8s %-10s %-12s %-12s %-10s%n",
                    c.getId(),
                    c.getStatus().name(),
                    c.getVm().getId(),
                    df.format(c.getExecStartTime()),
                    df.format(c.getFinishTime()),
                    df.format(c.getActualCpuTime()));
        }
        System.out.println("=".repeat(68));
    }
}