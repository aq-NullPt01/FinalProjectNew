package project.process;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import io.grpc.Channel;
import io.grpc.StatusRuntimeException;

import project.grpc.storage.DataStorageServiceGrpc;
import project.grpc.storage.StorageIntegerList;
import project.grpc.storage.StorageReadRequest;
import project.grpc.storage.StorageReadResponse;
import project.grpc.storage.StorageWriteRequest;
import project.grpc.storage.StorageWriteResponse;

/**
 * Implements the Data Storage API using a remote gRPC server.
 */
public class GrpcDataStorageClient implements DataStorageAPI {

    private static final int TIMEOUT = 30;

    private final DataStorageServiceGrpc.DataStorageServiceBlockingStub stub;

    /**
     * Creates the remote storage client.
     *
     * @param channel connection to the storage server
     */
    public GrpcDataStorageClient(Channel channel) {

        Objects.requireNonNull(
                channel, "Storage channel cannot be null");

        stub = DataStorageServiceGrpc.newBlockingStub(channel);
    }

    /**
     * Reads input through the remote storage service.
     *
     * @param source input source
     * @return integer data returned by the storage server
     */
    @Override
    public IntegerData readInputData(InputSource source) {

        Objects.requireNonNull(
                source, "Input source cannot be null");

        StorageReadRequest.Builder request =
                StorageReadRequest.newBuilder();

        if (source instanceof InMemoryInputSource) {

            InMemoryInputSource memorySource =
                    (InMemoryInputSource) source;

            StorageIntegerList numbers =
                    StorageIntegerList.newBuilder()
                            .addAllValues(memorySource.getValues())
                            .build();

            request.setNumbers(numbers);

        } else {

            String location = source.getLocation();

            if (location == null || location.trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Input location cannot be empty");
            }

            request.setLocation(location);
        }

        try {

            StorageReadResponse response = stub
                    .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                    .readInput(request.build());

            List<Integer> values =
                    new ArrayList<>(response.getValuesList());

            return () -> values;

        } catch (StatusRuntimeException exception) {

            throw new IllegalStateException(
                    "Remote storage read failed: "
                    + exception.getStatus(),
                    exception);
        }
    }

    /**
     * Writes output through the remote storage service.
     *
     * @param destination output destination
     * @param data formatted computation results
     */
    @Override
    public void writeOutputData(
            OutputDestination destination,
            OutputData data) {

        Objects.requireNonNull(
                destination, "Output destination cannot be null");

        Objects.requireNonNull(
                data, "Output data cannot be null");

        String location = destination.getLocation();
        String output = data.getData();

        if (location == null || location.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Output location cannot be empty");
        }

        if (output == null) {

            throw new IllegalArgumentException(
                    "Output data cannot be null");
        }

        StorageWriteRequest request =
                StorageWriteRequest.newBuilder()
                        .setLocation(location)
                        .setData(output)
                        .build();

        try {

            StorageWriteResponse response = stub
                    .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                    .writeOutput(request);

            if (!response.getSuccess()) {

                throw new IllegalStateException(
                        response.getMessage());
            }

        } catch (StatusRuntimeException exception) {

            throw new IllegalStateException(
                    "Remote storage write failed: "
                    + exception.getStatus(),
                    exception);
        }
    }
}

