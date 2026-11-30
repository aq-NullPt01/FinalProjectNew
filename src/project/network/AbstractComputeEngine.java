
package project.network;

import java.util.UUID;

import project.conceptual.ComputationAPI;
import project.handler.JobHandler;
import project.process.DataStorageAPI;

public abstract class AbstractComputeEngine {

    protected final JobHandler handler;

    protected AbstractComputeEngine(DataStorageAPI storage, ComputationAPI computation) {

        this.handler = new JobHandler(storage, computation);
    }

    protected JobResponse createResponse( boolean accepted, String message) {

        String jobId = UUID.randomUUID().toString();

        return new JobResponse() {

            @Override
            public boolean isAccepted() {
                return accepted;
            }

            @Override
            public String getJobId() {
                return jobId;
            }

            @Override
            public String getMessage() {
                return message;
            }
        };
    }
}
