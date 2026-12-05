
package project.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import io.grpc.stub.StreamObserver;

import project.grpc.compute.ComputeJobRequest;
import project.grpc.compute.ComputeJobResponse;
import project.grpc.compute.ComputeServiceGrpc;
import project.network.ComputeEngineAPI;
import project.network.JobRequest;
import project.network.JobResponse;
import project.network.ResultDelimiters;
import project.process.InMemoryInputSource;
import project.process.InputSource;
import project.process.OutputDestination;

/**
 * Connects gRPC requests to the existing compute engine.
 */
public class ComputeGrpcService
        extends ComputeServiceGrpc.ComputeServiceImplBase {

    private final ComputeEngineAPI engine;

    public ComputeGrpcService(ComputeEngineAPI engine) {

        this.engine = Objects.requireNonNull(
                engine, "Compute engine cannot be null");
    }

    @Override
    public void submitJob(
            ComputeJobRequest request,
            StreamObserver<ComputeJobResponse> responseObserver) {

        ComputeJobResponse grpcResponse;

        try {

            List<Integer> values = getInputValues(request);

            if (values.isEmpty()) {
                throw new IllegalArgumentException(
                        "At least one integer is required");
            }

            if (request.getOutputPath().trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Output path cannot be empty");
            }

            InputSource input =
                    new InMemoryInputSource(values);

            OutputDestination output =
                    request::getOutputPath;

            ResultDelimiters delimiters =
                    createDelimiters(request);

            JobRequest job = new JobRequest() {

                @Override
                public InputSource getInputSource() {
                    return input;
                }

                @Override
                public OutputDestination getOutputDestination() {
                    return output;
                }

                @Override
                public ResultDelimiters getDelimiters() {
                    return delimiters;
                }
            };

            JobResponse result = engine.submitJob(job);

            grpcResponse = ComputeJobResponse.newBuilder()
                    .setAccepted(result.isAccepted())
                    .setJobId(result.getJobId())
                    .setMessage(result.getMessage())
                    .build();

        } catch (Exception exception) {

            grpcResponse = ComputeJobResponse.newBuilder()
                    .setAccepted(false)
                    .setMessage(
                            "Job failed: "
                            + exception.getMessage())
                    .build();
        }

        responseObserver.onNext(grpcResponse);
        responseObserver.onCompleted();
    }

    private List<Integer> getInputValues(
            ComputeJobRequest request) {

        switch (request.getInputCase()) {

            case NUMBERS:
                return new ArrayList<>(
                        request.getNumbers().getValuesList());

            case FILE_CONTENTS:
                return parseFileContents(
                        request.getFileContents());

            default:
                throw new IllegalArgumentException(
                        "No input was provided");
        }
    }

    private List<Integer> parseFileContents(String contents) {

        List<Integer> values = new ArrayList<>();

        String trimmed = contents.trim();

        if (trimmed.isEmpty()) {
            return values;
        }

        String[] numbers = trimmed.split("[,\\s]+");

        for (String number : numbers) {

            try {

                values.add(Integer.parseInt(number));

            } catch (NumberFormatException exception) {

                throw new IllegalArgumentException(
                        "Invalid integer: " + number,
                        exception);
            }
        }

        return values;
    }

    private ResultDelimiters createDelimiters(
            ComputeJobRequest request) {

        ResultDelimiters defaults =
                ResultDelimiters.defaults();

        String inputResultDelimiter =
                request.hasInputResultDelimiter()
                ? request.getInputResultDelimiter()
                : defaults.getInputResultDelimiter();

        String resultDelimiter =
                request.hasResultDelimiter()
                ? request.getResultDelimiter()
                : defaults.getResultDelimiter();

        return new ResultDelimiters() {

            @Override
            public String getInputResultDelimiter() {
                return inputResultDelimiter;
            }

            @Override
            public String getResultDelimiter() {
                return resultDelimiter;
            }
        };
    }
}
