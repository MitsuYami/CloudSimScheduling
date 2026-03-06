import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import schedulers.FCFSScheduler;
import schedulers.MinMinScheduler;
import schedulers.GAScheduler;
import schedulers.PSOScheduler;
import metrics.PerformanceMetrics;
import faulttolerance.FaultToleranceManager;

import java.util.*;
import java.text.DecimalFormat;

/**
 * CloudSimMain.java
 * Entry point for the CloudSim-based task scheduling simulation.
 * Compares FCFS, Min-Min, GA, and PSO schedulers with fault tolerance.
 */
public class CloudSimMain {

    // ─── Simulation Parameters ───────────────────────────────────────────────
    private static final int NUM_VMS        = 10;
    private static final int NUM_CLOUDLETS  = 30;
    private static final int NUM_USERS      = 1;

    public static void main(String[] args) {
        System.out.println("=======================================================");
        System.out.println("  CloudSim Intelligent Scheduling Simulation");
        System.out.println("  Comparing: FCFS | Min-Min | GA | PSO");
        System.out.println("  With Fault Tolerance: VM Failure Simulation");
        System.out.println("=======================================================\n");

        // Run each scheduler and collect metrics
        double[] fcfsMetrics   = runSimulation("FCFS",   false);
        double[] minminMetrics = runSimulation("MinMin", false);
        double[] gaMetrics     = runSimulation("GA",     false);
        double[] psoMetrics    = runSimulation("PSO",    false);

        System.out.println("\n=======================================================");
        System.out.println("  Fault Tolerance Simulation (With VM Failures)");
        System.out.println("=======================================================\n");

        double[] fcfsFT  = runSimulation("FCFS",   true);
        double[] gaFT    = runSimulation("GA",      true);
        double[] psoFT   = runSimulation("PSO",     true);

        // Print final comparison table
        printComparisonTable(fcfsMetrics, minminMetrics, gaMetrics, psoMetrics,
                fcfsFT, gaFT, psoFT);
    }

    /**
     * Runs a complete simulation for a given scheduler.
     * @param schedulerType  "FCFS", "MinMin", "GA", or "PSO"
     * @param faultEnabled   whether VM failures are simulated
     * @return double[] { makespan, avgExecTime, resourceUtilization }
     */
    public static double[] runSimulation(String schedulerType, boolean faultEnabled) {
        System.out.println(">>> Running " + schedulerType +
                (faultEnabled ? " [Fault Tolerance ON]" : "") + " ...");

        try {
            // 1. Initialize CloudSim
            Calendar calendar = Calendar.getInstance();
            CloudSim.init(NUM_USERS, calendar, false);

            // 2. Create Datacenter
            Datacenter datacenter = createDatacenter("Datacenter_0");

            // 3. Create Broker
            DatacenterBroker broker = new DatacenterBroker("Broker_" + schedulerType);

            // 4. Create VMs
            List<Vm> vmList = createVMs(broker.getId(), NUM_VMS);
            broker.submitVmList(vmList);

            // 5. Create Cloudlets (tasks)
            List<Cloudlet> cloudletList = createCloudlets(broker.getId(), NUM_CLOUDLETS);

            // 6. Apply fault tolerance if enabled (simulate VM failures)
            FaultToleranceManager ftManager = null;
            if (faultEnabled) {
                ftManager = new FaultToleranceManager(vmList, cloudletList);
                cloudletList = ftManager.applyFaultTolerance();
                System.out.println("   [FT] Simulated " + ftManager.getFailedVMCount()
                        + " VM failure(s). Tasks rescheduled.");
            }

            // 7. Apply chosen scheduling algorithm
            List<Cloudlet> scheduledCloudlets;
            switch (schedulerType) {
                case "MinMin":
                    scheduledCloudlets = MinMinScheduler.schedule(cloudletList, vmList);
                    break;
                case "GA":
                    scheduledCloudlets = GAScheduler.schedule(cloudletList, vmList);
                    break;
                case "PSO":
                    scheduledCloudlets = PSOScheduler.schedule(cloudletList, vmList);
                    break;
                default: // FCFS
                    scheduledCloudlets = FCFSScheduler.schedule(cloudletList, vmList);
                    break;
            }

            // 8. Submit cloudlets to broker
            broker.submitCloudletList(scheduledCloudlets);

            // 9. Start simulation
            CloudSim.startSimulation();
            CloudSim.stopSimulation();

            // 10. Collect results
            List<Cloudlet> finishedCloudlets = broker.getCloudletReceivedList();

            // 11. Calculate and print metrics
            double[] metrics = PerformanceMetrics.calculate(finishedCloudlets, vmList);
            PerformanceMetrics.print(schedulerType, metrics, faultEnabled);

            return metrics;

        } catch (Exception e) {
            System.err.println("Simulation failed for " + schedulerType + ": " + e.getMessage());
            return new double[]{0, 0, 0};
        }
    }

    /**
     * Creates a Datacenter with a set of hosts.
     */
    private static Datacenter createDatacenter(String name) throws Exception {
        List<Host> hostList = new ArrayList<>();

        // Each host: 8 cores, 16GB RAM, 1TB storage, 10Gbps BW
        for (int i = 0; i < 5; i++) {
            List<Pe> peList = new ArrayList<>();
            for (int j = 0; j < 8; j++) {
                peList.add(new Pe(j, new PeProvisionerSimple(3000))); // 3000 MIPS per core
            }
            hostList.add(new Host(
                    i,
                    new RamProvisionerSimple(16384),   // 16 GB RAM
                    new BwProvisionerSimple(10000),    // 10 Gbps
                    1000000,                           // 1 TB storage
                    peList,
                    new VmSchedulerTimeShared(peList)
            ));
        }

        DatacenterCharacteristics characteristics = new DatacenterCharacteristics(
                "x86", "Linux", "Xen",
                hostList, 10.0, 3.0, 0.05, 0.001, 0.0
        );

        return new Datacenter(name, characteristics,
                new VmAllocationPolicySimple(hostList),
                new LinkedList<>(), 0);
    }

    /**
     * Creates a list of heterogeneous VMs.
     */
    public static List<Vm> createVMs(int brokerId, int count) {
        List<Vm> list = new ArrayList<>();
        int[] mips   = {500, 1000, 1500, 2000, 2500, 500, 1000, 1500, 2000, 2500};
        int[] ram    = {512, 1024, 1024, 2048, 2048, 512, 1024, 1024, 2048, 2048};

        for (int i = 0; i < count; i++) {
            int m = mips[i % mips.length];
            int r = ram[i % ram.length];
            Vm vm = new Vm(i, brokerId, m, 1, r, 1000, 10000,
                    "Xen", new CloudletSchedulerTimeShared());
            list.add(vm);
        }
        return list;
    }

    /**
     * Creates a list of cloudlets (tasks) with varying lengths.
     */
    public static List<Cloudlet> createCloudlets(int brokerId, int count) {
        List<Cloudlet> list = new ArrayList<>();
        UtilizationModel utilModel = new UtilizationModelFull();
        Random rand = new Random(42); // fixed seed for reproducibility

        for (int i = 0; i < count; i++) {
            long length     = 1000 + rand.nextInt(9000); // 1000–10000 MI
            long fileSize   = 300 + rand.nextInt(700);
            long outputSize = 300;
            int  pesNumber  = 1;

            Cloudlet cloudlet = new Cloudlet(
                    i, length, pesNumber, fileSize, outputSize,
                    utilModel, utilModel, utilModel
            );
            cloudlet.setUserId(brokerId);
            list.add(cloudlet);
        }
        return list;
    }

    /**
     * Prints a final comparison table of all schedulers.
     */
    private static void printComparisonTable(double[] fcfs, double[] minmin,
                                             double[] ga,   double[] pso,
                                             double[] fcfsFT, double[] gaFT,
                                             double[] psoFT) {
        DecimalFormat df = new DecimalFormat("#.##");
        System.out.println("\n╔══════════════════════╦════════════╦══════════════╦═══════════════╗");
        System.out.println("║ Scheduler            ║ Makespan(s)║ Avg Exec (s) ║ Utilization % ║");
        System.out.println("╠══════════════════════╬════════════╬══════════════╬═══════════════╣");
        System.out.printf("║ FCFS                 ║ %-10s ║ %-12s ║ %-13s ║%n",
                df.format(fcfs[0]), df.format(fcfs[1]), df.format(fcfs[2]));
        System.out.printf("║ Min-Min              ║ %-10s ║ %-12s ║ %-13s ║%n",
                df.format(minmin[0]), df.format(minmin[1]), df.format(minmin[2]));
        System.out.printf("║ GA                   ║ %-10s ║ %-12s ║ %-13s ║%n",
                df.format(ga[0]), df.format(ga[1]), df.format(ga[2]));
        System.out.printf("║ PSO                  ║ %-10s ║ %-12s ║ %-13s ║%n",
                df.format(pso[0]), df.format(pso[1]), df.format(pso[2]));
        System.out.println("╠══════════════════════╬════════════╬══════════════╬═══════════════╣");
        System.out.printf("║ FCFS + FT            ║ %-10s ║ %-12s ║ %-13s ║%n",
                df.format(fcfsFT[0]), df.format(fcfsFT[1]), df.format(fcfsFT[2]));
        System.out.printf("║ GA   + FT            ║ %-10s ║ %-12s ║ %-13s ║%n",
                df.format(gaFT[0]), df.format(gaFT[1]), df.format(gaFT[2]));
        System.out.printf("║ PSO  + FT            ║ %-10s ║ %-12s ║ %-13s ║%n",
                df.format(psoFT[0]), df.format(psoFT[1]), df.format(psoFT[2]));
        System.out.println("╚══════════════════════╩════════════╩══════════════╩═══════════════╝");
    }
}