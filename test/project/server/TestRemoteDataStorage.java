
package project.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

import project.conceptual.ComputationAPIImpl;

import project.grpc.compute.ComputeJobRequest;
import project.grpc.compute.ComputeJobResponse;
import project.grpc.compute.ComputeServiceGrpc;
import project.grpc.compute.IntegerList;

import project.network.ComputeEngineAPI;
import project.network.MultiThreadedComputeEngineAPIImpl;

import project.process.DataStorageAPI;
import project.process.DataStorageAPIImpl;
import project.process.GrpcDataStorageClient;
import project.process.InMemoryInputSource;
import project.process.IntegerData;

/**
 * Integration tests for remote storage and compute services.
 */
public class TestRemoteDataStorage {

    private static final int TIMEOUT = 10;

    private Server storageServer;
    private Server computeServer;

    private ManagedChannel storageChannel;
    private ManagedChannel computeChannel;

    private DataStorageAPI remoteStorage;

    private ComputeServiceGrpc
            .ComputeServiceBlockingStub computeStub;

    @TempDir
    Path tempDirectory;

    /**
     * Starts real storage and compute gRPC services.
     *
     * @throws Exception if server initialization fails
     */
    @BeforeEach
    public void setUp() throws Exception {

        storageServer = NettyServerBuilder
                .forAddress(new InetSocketAddress(
                        "127.0.0.1", 0))
                .addService(new DataStorageGrpcService(
                        new DataStorageAPIImpl()))
                .build()
                .start();

        storageChannel = ManagedChannelBuilder
                .forAddress(
                        "127.0.0.1",
                        storageServer.getPort())
                .usePlaintext()
                .build();

        remoteStorage =
                new GrpcDataStorageClient(storageChannel);

        ComputeEngineAPI engine =
                new MultiThreadedComputeEngineAPIImpl(
                        remoteStorage,
                        new ComputationAPIImpl());

        computeServer = NettyServerBuilder
                .forAddress(new InetSocketAddress(
                        "127.0.0.1", 0))
                .addService(new ComputeGrpcService(engine))
                .build()
                .start();

        computeChannel = ManagedChannelBuilder
                .forAddress(
                        "127.0.0.1",
                        computeServer.getPort())
                .usePlaintext()
                .build();

        computeStub =
                ComputeServiceGrpc.newBlockingStub(
                        computeChannel);
    }

    /**
     * Releases channels and servers after each test.
     *
     * @throws InterruptedException if shutdown is interrupted
     */
    @AfterEach
    public void tearDown() throws InterruptedException {

        if (computeChannel != null) {
            computeChannel.shutdownNow();
        }

        if (computeServer != null) {
            computeServer.shutdownNow();
        }

        if (storageChannel != null) {
            storageChannel.shutdownNow();
        }

        if (storageServer != null) {
            storageServer.shutdownNow();
        }

        if (computeChannel != null) {
            computeChannel.awaitTermination(
                    TIMEOUT, TimeUnit.SECONDS);
        }

        if (computeServer != null) {
            computeServer.awaitTermination(
                    TIMEOUT, TimeUnit.SECONDS);
        }

        if (storageChannel != null) {
            storageChannel.awaitTermination(
                    TIMEOUT, TimeUnit.SECONDS);
        }

        if (storageServer != null) {
            storageServer.awaitTermination(
                    TIMEOUT, TimeUnit.SECONDS);
        }
    }

    /**
     * Verifies remote in-memory input.
     */
    @Test
    public void testRemoteMemoryInput() {

        List<Integer> expected = List.of(1, 5, 10);

        InMemoryInputSource source =
                new InMemoryInputSource(expected);

        IntegerData result =
                remoteStorage.readInputData(source);

        assertEquals(expected, result.getValues());
    }

    /**
     * Verifies that the remote storage server reads files.
     *
     * @throws Exception if file operations fail
     */
    @Test
    public void testRemoteFileInput() throws Exception {

        Path input = tempDirectory.resolve("input.txt");

        Files.writeString(
                input,
                "1,15,10,5,2,3,8",
                StandardCharsets.UTF_8);

        IntegerData result = remoteStorage.readInputData(
                () -> input.toString());

        assertEquals(
                List.of(1, 15, 10, 5, 2, 3, 8),
                result.getValues());
    }

    /**
     * Verifies remote file output.
     *
     * @throws Exception if file operations fail
     */
    @Test
    public void testRemoteFileOutput() throws Exception {

        Path output = tempDirectory.resolve("output.txt");

        String expected = "5:3,4,5;10:3,4,5,6,8,10";

        remoteStorage.writeOutputData(
                () -> output.toString(),
                () -> expected);

        assertTrue(Files.exists(output));

        assertEquals(
                expected,
                Files.readString(
                        output, StandardCharsets.UTF_8));
    }

    /**
     * Verifies the complete pipeline using integer input.
     *
     * @throws Exception if file operations fail
     */
    @Test
    public void testEndToEndIntegerInput() throws Exception {

        Path output =
                tempDirectory.resolve("integerResults.txt");

        IntegerList numbers = IntegerList.newBuilder()
                .addAllValues(List.of(1, 5, 10))
                .build();

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setNumbers(numbers)
                        .setOutputPath(output.toString())
                        .build();

        ComputeJobResponse response = computeStub
                .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                .submitJob(request);

        assertTrue(
                response.getAccepted(),
                response.getMessage());

        assertFalse(response.getJobId().isEmpty());

        assertTrue(Files.exists(output));

        assertEquals(
                "1:;5:3,4,5;10:3,4,5,6,8,10",
                Files.readString(
                        output, StandardCharsets.UTF_8));
    }

    /**
     * Verifies uploaded input and custom delimiters.
     *
     * @throws Exception if file operations fail
     */
    @Test
    public void testEndToEndFileContents() throws Exception {

        Path output =
                tempDirectory.resolve("fileResults.txt");

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setFileContents("5,10")
                        .setOutputPath(output.toString())
                        .setInputResultDelimiter("=")
                        .setResultDelimiter("|")
                        .build();

        ComputeJobResponse response = computeStub
                .withDeadlineAfter(TIMEOUT, TimeUnit.SECONDS)
                .submitJob(request);

        assertTrue(
                response.getAccepted(),
                response.getMessage());

        assertTrue(Files.exists(output));

        assertEquals(
                "5=3,4,5|10=3,4,5,6,8,10",
                Files.readString(
                        output, StandardCharsets.UTF_8));
    }

    /**
     * Verifies that remote storage errors are propagated.
     */
    @Test
    public void testMissingRemoteInputFile() {

        Path missing =
                tempDirectory.resolve("missing.txt");

        assertThrows(
                IllegalStateException.class,
                () -> remoteStorage.readInputData(
                        () -> missing.toString()));
    }

    /**
     * Verifies failure when the storage server is unavailable.
     *
     * @throws Exception if server shutdown fails
     */
    @Test
    public void testStorageServerUnavailable()
            throws Exception {

        storageServer.shutdownNow();

        assertTrue(storageServer.awaitTermination(
                TIMEOUT, TimeUnit.SECONDS));

        Path output =
                tempDirectory.resolve("failure.txt");

        IntegerList numbers = IntegerList.newBuilder()
                .addAllValues(List.of(5, 10))
                .build();

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setNumbers(numbers)
                        .setOutputPath(output.toString())
                        .build();

        ComputeJobResponse response = computeStub
                .withDeadlineAfter(40, TimeUnit.SECONDS)
                .submitJob(request);

        assertFalse(response.getAccepted());

        assertTrue(
                response.getMessage()
                        .contains("Remote storage"));

        assertFalse(Files.exists(output));
    }
}
