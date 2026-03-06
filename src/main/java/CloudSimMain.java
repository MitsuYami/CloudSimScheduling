import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.DatacenterSimple;
import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.hosts.HostSimple;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.resources.PeSimple;
import org.cloudsimplus.utilizationmodels.UtilizationModelFull;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;
import schedulers.FCFSScheduler;
import schedulers.MinMinScheduler;
import schedulers.GAScheduler;
import schedulers.PSOScheduler;
import faulttolerance.FaultToleranceManager;
import metrics.PerformanceMetrics;

import java.text.DecimalFormat;
import java.util.*;

/**
 * CloudSimMain.java
 * Entry point for CloudSim Plus based task scheduling simulation.
 * Compares FCFS, Min-Min, GA, and PSO schedulers with fault tolerance.
 */
public class CloudSimMain {

    public static final int NUM_VMS       = 10;
    public static final int NUM_CLOUDLETS = 30;
    public static final int NUM_HOSTS     = 5;

    public static void main(String[] args) {
        System.out.println("=======================================================");
        System.out.println("  CloudSim Plus - Intelligent Scheduling Simulation");
        System.out.println("  Comparing: FCFS | Min-Min | GA | PSO");
        System.out.println("  Fault Tolerance: VM Failure Simulation Enabled");
        System.out.println("=======================================================\n");

        double[] fcfsMetrics   = runSimulation("FCFS",   false);
        double[] minminMetrics = runSimulation("MinMin", false);
        double[] gaMetrics     = runSimulation("GA",     false);
        double[] psoMetrics    = runSimulation("PSO",    false);

        System.out.println("\n=======================================================");
        System.out.println("  Fault Tolerance Simulation (With VM Failures)");
        System.out.println("=======================================================\n");

        double[] fcfsFT = runSimulation("FCFS", true);
        double[] gaFT   = runSimulation("GA",   true);
        double[] psoFT  = runSimulation("PSO",  true);

        printComparisonTable(fcfsMetrics, minminMetrics, gaMetrics, psoMetrics,
                fcfsFT, gaFT, psoFT);
    }

    public static double[] runSimulation(String schedulerType, boolean faultEnabled) {
        System.out.println(">>> Running " + schedulerType
                + (faultEnabled ? " [Fault Tolerance ON]" : "") + " ...");

        CloudSimPlus simulation      = new CloudSimPlus();
        DatacenterSimple datacenter  = createDatacenter(simulation);
        DatacenterBrokerSimple broker = new DatacenterBrokerSimple(simulation);

        List<Vm>       vmList       = createVMs();
        List<Cloudlet> cloudletList = createCloudlets();

        broker.submitVmList(vmList);

        if (faultEnabled) {
            FaultToleranceManager ftManager =
                    new FaultToleranceManager(vmList, cloudletList, broker);
            cloudletList = ftManager.applyFaultTolerance();
            System.out.println("   [FT] Failed VMs: " + ftManager.getFailedVMCount()
                    + " | Rescheduled: "     + ftManager.getRescheduledCount());
        }

        switch (schedulerType) {
            case "MinMin": MinMinScheduler.schedule(cloudletList, vmList, broker); break;
            case "GA":     GAScheduler.schedule(cloudletList, vmList, broker);     break;
            case "PSO":    PSOScheduler.schedule(cloudletList, vmList, broker);    break;
            default:       FCFSScheduler.schedule(cloudletList, vmList, broker);   break;
        }

        broker.submitCloudletList(cloudletList);
        simulation.start();

        List<Cloudlet> finished = broker.getCloudletFinishedList();
        double[] metrics = PerformanceMetrics.calculate(finished, vmList);
        PerformanceMetrics.print(schedulerType, metrics, faultEnabled);
        return metrics;
    }

    public static DatacenterSimple createDatacenter(CloudSimPlus simulation) {
        List<Host> hostList = new ArrayList<>();
        for (int i = 0; i < NUM_HOSTS; i++) {
            List<Pe> peList = new ArrayList<>();
            for (int j = 0; j < 8; j++) peList.add(new PeSimple(3000));
            hostList.add(new HostSimple(16384, 10000, 1000000, peList));
        }
        return new DatacenterSimple(simulation, hostList);
    }

    public static List<Vm> createVMs() {
        List<Vm> list = new ArrayList<>();
        int[] mips = {500, 1000, 1500, 2000, 2500, 500, 1000, 1500, 2000, 2500};
        int[] ram  = {512, 1024, 1024, 2048, 2048, 512, 1024, 1024, 2048, 2048};
        for (int i = 0; i < NUM_VMS; i++) {
            list.add(new VmSimple(mips[i], 1).setRam(ram[i]).setBw(1000).setSize(10000));
        }
        return list;
    }

    public static List<Cloudlet> createCloudlets() {
        List<Cloudlet> list = new ArrayList<>();
        Random rand = new Random(42);
        for (int i = 0; i < NUM_CLOUDLETS; i++) {
            long length = 1000 + rand.nextInt(9000);
            list.add(new CloudletSimple(length, 1)
                    .setFileSize(300 + rand.nextInt(700))
                    .setOutputSize(300)
                    .setUtilizationModel(new UtilizationModelFull()));
        }
        return list;
    }

    private static void printComparisonTable(double[] fcfs,   double[] minmin,
                                             double[] ga,     double[] pso,
                                             double[] fcfsFT, double[] gaFT,
                                             double[] psoFT) {
        DecimalFormat df = new DecimalFormat("#.##");
        System.out.println("\n╔══════════════════════╦════════════╦══════════════╦═══════════════╗");
        System.out.println("║ Scheduler            ║ Makespan(s)║ Avg Exec (s) ║ Utilization % ║");
        System.out.println("╠══════════════════════╬════════════╬══════════════╬═══════════════╣");
        printRow("FCFS",      fcfs,   df);
        printRow("Min-Min",   minmin, df);
        printRow("GA",        ga,     df);
        printRow("PSO",       pso,    df);
        System.out.println("╠══════════════════════╬════════════╬══════════════╬═══════════════╣");
        printRow("FCFS + FT", fcfsFT, df);
        printRow("GA   + FT", gaFT,   df);
        printRow("PSO  + FT", psoFT,  df);
        System.out.println("╚══════════════════════╩════════════╩══════════════╩═══════════════╝");
    }

    private static void printRow(String name, double[] m, DecimalFormat df) {
        System.out.printf("║ %-20s ║ %-10s ║ %-12s ║ %-13s ║%n",
                name, df.format(m[0]), df.format(m[1]), df.format(m[2]));
    }
}