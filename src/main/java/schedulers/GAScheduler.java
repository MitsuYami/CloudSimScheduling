package schedulers;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.vms.Vm;

import java.util.*;

/**
 * GAScheduler.java
 * Genetic Algorithm based intelligent task scheduler for CloudSim Plus.
 *
 * Chromosome : int[] where index = cloudlet index, value = VM index
 * Fitness    : minimize makespan
 * Operators  : tournament selection, single-point crossover, random mutation
 */
public class GAScheduler {

    private static final int    POPULATION_SIZE = 50;
    private static final int    MAX_GENERATIONS = 100;
    private static final double CROSSOVER_RATE  = 0.8;
    private static final double MUTATION_RATE   = 0.05;
    private static final int    TOURNAMENT_SIZE = 5;
    private static final Random random          = new Random(42);

    public static void schedule(List<Cloudlet> cloudlets, List<Vm> vms,
                                DatacenterBrokerSimple broker) {
        int numCloudlets = cloudlets.size();
        int numVMs       = vms.size();

        // Initialize population
        int[][] population = new int[POPULATION_SIZE][numCloudlets];
        for (int i = 0; i < POPULATION_SIZE; i++)
            for (int j = 0; j < numCloudlets; j++)
                population[i][j] = random.nextInt(numVMs);

        int[]  bestChromosome = population[0].clone();
        double bestFitness    = makespan(bestChromosome, cloudlets, vms);

        // Evolve
        for (int gen = 0; gen < MAX_GENERATIONS; gen++) {
            int[][] next = new int[POPULATION_SIZE][numCloudlets];

            for (int i = 0; i < POPULATION_SIZE; i++) {
                double f = makespan(population[i], cloudlets, vms);
                if (f < bestFitness) {
                    bestFitness    = f;
                    bestChromosome = population[i].clone();
                }
            }

            for (int i = 0; i < POPULATION_SIZE; i += 2) {
                int[] p1 = tournamentSelect(population, cloudlets, vms);
                int[] p2 = tournamentSelect(population, cloudlets, vms);
                int[][] children = crossover(p1, p2, numCloudlets);
                mutate(children[0], numVMs);
                mutate(children[1], numVMs);
                next[i] = children[0];
                if (i + 1 < POPULATION_SIZE) next[i + 1] = children[1];
            }
            population = next;
        }

        // Bind cloudlets to VMs using best chromosome
        for (int i = 0; i < numCloudlets; i++) {
            broker.bindCloudletToVm(cloudlets.get(i), vms.get(bestChromosome[i]));
        }
        System.out.printf("   [GA]  Best Makespan: %.2f s%n", bestFitness);
    }

    private static double makespan(int[] chromosome, List<Cloudlet> cloudlets, List<Vm> vms) {
        double[] vmTime = new double[vms.size()];
        for (int i = 0; i < chromosome.length; i++) {
            vmTime[chromosome[i]] += cloudlets.get(i).getLength() / vms.get(chromosome[i]).getMips();
        }
        double max = 0;
        for (double t : vmTime) max = Math.max(max, t);
        return max;
    }

    private static int[] tournamentSelect(int[][] pop, List<Cloudlet> cloudlets, List<Vm> vms) {
        int[]  best    = null;
        double bestFit = Double.MAX_VALUE;
        for (int i = 0; i < TOURNAMENT_SIZE; i++) {
            int[]  c = pop[random.nextInt(POPULATION_SIZE)];
            double f = makespan(c, cloudlets, vms);
            if (f < bestFit) { bestFit = f; best = c; }
        }
        return best;
    }

    private static int[][] crossover(int[] p1, int[] p2, int len) {
        int[] c1 = p1.clone(), c2 = p2.clone();
        if (random.nextDouble() < CROSSOVER_RATE) {
            int pt = random.nextInt(len);
            for (int i = pt; i < len; i++) {
                int t = c1[i]; c1[i] = c2[i]; c2[i] = t;
            }
        }
        return new int[][]{c1, c2};
    }

    private static void mutate(int[] chromosome, int numVMs) {
        for (int i = 0; i < chromosome.length; i++)
            if (random.nextDouble() < MUTATION_RATE)
                chromosome[i] = random.nextInt(numVMs);
    }
}