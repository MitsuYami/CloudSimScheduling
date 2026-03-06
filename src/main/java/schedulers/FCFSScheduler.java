package schedulers;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.vms.Vm;

import java.util.List;

/**
 * FCFSScheduler.java
 * First Come First Served scheduling algorithm.
 * Assigns cloudlets to VMs in arrival order using round-robin.
 */
public class FCFSScheduler {

    public static void schedule(List<Cloudlet> cloudlets, List<Vm> vms,
                                DatacenterBrokerSimple broker) {
        int vmCount = vms.size();
        for (int i = 0; i < cloudlets.size(); i++) {
            broker.bindCloudletToVm(cloudlets.get(i), vms.get(i % vmCount));
        }
    }
}