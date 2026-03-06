package schedulers;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.vms.Vm;

import java.util.*;

/**
 * MinMinScheduler.java
 * Min-Min scheduling algorithm for CloudSim Plus.
 * Assigns the task with the minimum completion time to its best VM.
 */
public class MinMinScheduler {

    public static void schedule(List<Cloudlet> cloudlets, List<Vm> vms,
                                DatacenterBrokerSimple broker) {
        int numVMs       = vms.size();
        double[] vmReady = new double[numVMs];
        Arrays.fill(vmReady, 0.0);

        List<Cloudlet> unscheduled = new ArrayList<>(cloudlets);

        while (!unscheduled.isEmpty()) {
            double   minCompletion = Double.MAX_VALUE;
            Cloudlet bestCloudlet  = null;
            int      bestVMIndex   = 0;

            for (Cloudlet c : unscheduled) {
                for (int v = 0; v < numVMs; v++) {
                    double execTime   = c.getLength() / vms.get(v).getMips();
                    double completion = vmReady[v] + execTime;
                    if (completion < minCompletion) {
                        minCompletion = completion;
                        bestCloudlet  = c;
                        bestVMIndex   = v;
                    }
                }
            }

            if (bestCloudlet != null) {
                broker.bindCloudletToVm(bestCloudlet, vms.get(bestVMIndex));
                vmReady[bestVMIndex] += bestCloudlet.getLength() / vms.get(bestVMIndex).getMips();
                unscheduled.remove(bestCloudlet);
            }
        }
    }
}