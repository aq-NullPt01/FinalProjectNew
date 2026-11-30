
package project.network;

import project.conceptual.ComputationAPI;
import project.process.DataStorageAPI;

public class MultiThreadedComputeEngineAPIImpl extends AbstractComputeEngine   implements ComputeEngineAPI {

    public MultiThreadedComputeEngineAPIImpl(DataStorageAPI storage, ComputationAPI computation) {

        super(storage, computation);
    }

    @Override
    public JobResponse submitJob(JobRequest request) {

        try {

            handler.executeParallel(request);

            return createResponse( true, "Job completed successfully");

        } catch (Exception exception) {

            return createResponse( false, "Job failed: "+ exception.getMessage());
        }
    }
}
