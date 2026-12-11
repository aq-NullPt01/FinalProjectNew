
package project.server;

import java.util.Objects;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import project.grpc.storage.DataStorageServiceGrpc;
import project.grpc.storage.StorageReadRequest;
import project.grpc.storage.StorageReadResponse;
import project.grpc.storage.StorageWriteRequest;
import project.grpc.storage.StorageWriteResponse;

import project.process.DataStorageAPI;
import project.process.InMemoryInputSource;
import project.process.InputSource;
import project.process.IntegerData;
import project.process.OutputData;
import project.process.OutputDestination;

/**
 * Provides remote access to the Data Storage API.
 */
public class DataStorageGrpcService
        extends DataStorageServiceGrpc.DataStorageServiceImplBase {

    private final DataStorageAPI storage;

    /**
     * Creates the storage service.
     *
     * @param storage underlying storage implementation
     */
    public DataStorageGrpcService(DataStorageAPI storage) {

        this.storage = Objects.requireNonNull(
                storage, "Storage cannot be null");
    }

    /**
     * Reads input data from a file or memory.
     *
     * @param request storage read request
     * @param responseObserver response observer
     */
    @Override
    public void readInput(
            StorageReadRequest request,
            StreamObserver<StorageReadResponse> responseObserver) {

        StorageReadResponse response;

        try {

            InputSource source;

            switch (request.getInputCase()) {

                case LOCATION:

                    source = request::getLocation;
                    break;

                case NUMBERS:

                    source = new InMemoryInputSource(
                            request.getNumbers().getValuesList());
                    break;

                default:

                    throw new IllegalArgumentException(
                            "No input source was provided");
            }

            IntegerData result = storage.readInputData(source);

            response = StorageReadResponse.newBuilder()
                    .addAllValues(result.getValues())
                    .build();

        } catch (IllegalArgumentException exception) {

            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription(exception.getMessage())
                            .asRuntimeException());

            return;

        } catch (Exception exception) {

            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription(exception.getMessage())
                            .asRuntimeException());

            return;
        }

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    /**
     * Writes computation results to an output file.
     *
     * @param request storage write request
     * @param responseObserver response observer
     */
    @Override
    public void writeOutput(
            StorageWriteRequest request,
            StreamObserver<StorageWriteResponse> responseObserver) {

        StorageWriteResponse response;

        try {

            OutputDestination destination =
                    request::getLocation;

            OutputData data = request::getData;

            storage.writeOutputData(destination, data);

            response = StorageWriteResponse.newBuilder()
                    .setSuccess(true)
                    .setMessage("Output written successfully")
                    .build();

        } catch (IllegalArgumentException exception) {

            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription(exception.getMessage())
                            .asRuntimeException());

            return;

        } catch (Exception exception) {

            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription(exception.getMessage())
                            .asRuntimeException());

            return;
        }

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
