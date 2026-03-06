package faulttolerance;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.vms.Vm;

import java.util.*;

/**
 * FaultToleranceManager.java
 * Simulates VM failures and reschedules affected cloudlets to healthy VMs.
 *
 * Fault Model:
 * - Each VM has a 20% probability of failure
 * - Cloudlets assigned to failed VMs are moved to the highest MIPS healthy VM
 */
public class FaultToleranceManager {

    private static final double FAILURE_PROBABILITY = 0.2;

    private final List<Vm>              vmList;
    private final List<Cloudlet>        cloudletList;
    private final DatacenterBrokerSimple broker;
    private final Set<Vm>               failedVMs;
    private int                         rescheduledCount;

    public FaultToleranceManager(List<Vm> vmList, List<Cloudlet> cloudletList,
                                 DatacenterBrokerSimple broker) {
        this.vmList          = vmList;
        this.cloudletList    = cloudletList;
        this.broker          = broker;
        this.failedVMs       = new HashSet<>();
        this.rescheduledCount = 0;
    }

    /**
     * Simulates VM failures and reschedules affected cloudlets.
     * @return updated cloudlet list
     */
    public List<Cloudlet> applyFaultTolerance() {
        Random random = new Random(99);

        // Step 1: Mark VMs as failed
        List<Vm> healthyVMs = new ArrayList<>();
        for (Vm vm : vmList) {
            if (random.nextDouble() < FAILURE_PROBABILITY) {
                failedVMs.add(vm);
                System.out.printf("   [FT] VM %d (MIPS: %.0f) FAILED%n",
                        vmList.indexOf(vm), vm.getMips());
            } else {
                healthyVMs.add(vm);
            }
        }

        // Edge case: keep at least one VM alive
        if (healthyVMs.isEmpty()) {
            Vm fallback = vmList.get(0);
            failedVMs.remove(fallback);
            healthyVMs.add(fallback);
            System.out.println("   [FT] All VMs failed — keeping VM 0 as fallback.");
        }

        // Step 2: Find best healthy VM (highest MIPS)
        Vm bestVM = healthyVMs.stream()
                .max(Comparator.comparingDouble(Vm::getMips))
                .orElse(healthyVMs.get(0));

        // Step 3: Rebind cloudlets that were on failed VMs
        for (Cloudlet cloudlet : cloudletList) {
            Vm assignedVm = cloudlet.getVm();
            if (assignedVm != null && failedVMs.contains(assignedVm)) {
                broker.bindCloudletToVm(cloudlet, bestVM);
                rescheduledCount++;
                System.out.printf("   [FT] Cloudlet %d rescheduled → VM %d%n",
                        cloudletList.indexOf(cloudlet), vmList.indexOf(bestVM));
            }
        }

        return cloudletList;
    }

    public int getFailedVMCount()    { return failedVMs.size(); }
    public int getRescheduledCount() { return rescheduledCount; }
}