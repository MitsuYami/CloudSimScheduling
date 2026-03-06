package schedulers;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.vms.Vm;

import java.util.*;

/**
 * PSOScheduler.java
 * Particle Swarm Optimization based task scheduler for CloudSim Plus.
 *
 * Each particle = a complete cloudlet-to-VM assignment (continuous position)
 * Fitness      = minimize makespan
 * Update rule  = standard PSO velocity + position update
 */
public class PSOScheduler {

    private static final int    NUM_PARTICLES  = 50;
    private static final int    MAX_ITERATIONS = 100;
    private static final double INERTIA        = 0.7;
    private static final double COGNITIVE      = 1.5;
    private static final double SOCIAL         = 1.5;
    private static final double V_MAX          = 4.0;
    private static final Random random         = new Random(42);

    public static void schedule(List<Cloudlet> cloudlets, List<Vm> vms,
                                DatacenterBrokerSimple broker) {
        int numCloudlets = cloudlets.size();
        int numVMs       = vms.size();

        double[][] pos     = new double[NUM_PARTICLES][numCloudlets];
        double[][] vel     = new double[NUM_PARTICLES][numCloudlets];
        double[][] pBest   = new double[NUM_PARTICLES][numCloudlets];
        double[]   pBestF  = new double[NUM_PARTICLES];
        double[]   gBest   = null;
        double     gBestF  = Double.MAX_VALUE;

        // Initialize
        for (int i = 0; i < NUM_PARTICLES; i++) {
            for (int j = 0; j < numCloudlets; j++) {
                pos[i][j] = random.nextDouble() * numVMs;
                vel[i][j] = (random.nextDouble() - 0.5) * V_MAX;
            }
            pBest[i]  = pos[i].clone();
            pBestF[i] = fitness(pos[i], cloudlets, vms, numVMs);
            if (pBestF[i] < gBestF) { gBestF = pBestF[i]; gBest = pos[i].clone(); }
        }

        // Iterate
        for (int iter = 0; iter < MAX_ITERATIONS; iter++) {
            for (int i = 0; i < NUM_PARTICLES; i++) {
                for (int j = 0; j < numCloudlets; j++) {
                    double r1 = random.nextDouble(), r2 = random.nextDouble();
                    vel[i][j] = INERTIA   * vel[i][j]
                            + COGNITIVE * r1 * (pBest[i][j] - pos[i][j])
                            + SOCIAL    * r2 * (gBest[j]    - pos[i][j]);
                    vel[i][j] = Math.max(-V_MAX, Math.min(V_MAX, vel[i][j]));
                    pos[i][j] = Math.max(0, Math.min(numVMs - 0.001, pos[i][j] + vel[i][j]));
                }
                double f = fitness(pos[i], cloudlets, vms, numVMs);
                if (f < pBestF[i]) { pBestF[i] = f; pBest[i] = pos[i].clone(); }
                if (f < gBestF)    { gBestF    = f; gBest    = pos[i].clone(); }
            }
        }

        // Bind cloudlets to VMs using global best
        for (int i = 0; i < numCloudlets; i++) {
            int vmIdx = Math.max(0, Math.min(numVMs - 1, (int) gBest[i]));
            broker.bindCloudletToVm(cloudlets.get(i), vms.get(vmIdx));
        }
        System.out.printf("   [PSO] Best Makespan: %.2f s%n", gBestF);
    }

    private static double fitness(double[] pos, List<Cloudlet> cloudlets,
                                  List<Vm> vms, int numVMs) {
        double[] vmTime = new double[numVMs];
        for (int i = 0; i < pos.length; i++) {
            int idx = Math.max(0, Math.min(numVMs - 1, (int) pos[i]));
            vmTime[idx] += cloudlets.get(i).getLength() / vms.get(idx).getMips();
        }
        double max = 0;
        for (double t : vmTime) max = Math.max(max, t);
        return max;
    }
}