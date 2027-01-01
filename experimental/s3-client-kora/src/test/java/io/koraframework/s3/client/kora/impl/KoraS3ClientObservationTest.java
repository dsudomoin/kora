package io.koraframework.s3.client.kora.impl;

import io.koraframework.http.client.common.HttpClient;
import io.koraframework.s3.client.kora.S3Client;
import io.koraframework.s3.client.kora.S3ClientConfig;
import io.koraframework.s3.client.kora.S3Credentials;
import io.koraframework.s3.client.kora.exception.S3ClientResponseException;
import io.koraframework.s3.client.kora.telemetry.S3ClientObservation;
import io.koraframework.s3.client.kora.telemetry.S3ClientTelemetry;
import io.opentelemetry.api.trace.Span;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class KoraS3ClientObservationTest {

    private static final S3Credentials CREDENTIALS = S3Credentials.of("access", "secret");
    private static final String BUCKET = "invalid bucket";

    static Stream<Named<Consumer<S3Client>>> operations() {
        var content = new byte[]{1};
        return Stream.of(
            Named.of("headObject", client -> client.headObject(CREDENTIALS, BUCKET, "key", null, true)),
            Named.of("getObject", client -> client.getObject(CREDENTIALS, BUCKET, "key", null, true)),
            Named.of("deleteObject", client -> client.deleteObject(CREDENTIALS, BUCKET, "key", null)),
            Named.of("deleteObjects", client -> client.deleteObjects(CREDENTIALS, BUCKET, List.of("key"))),
            Named.of("putObject", client -> client.putObject(CREDENTIALS, BUCKET, "key", null, content, 0, 1)),
            Named.of("createMultipartUpload", client -> client.createMultipartUpload(CREDENTIALS, BUCKET, "key", null)),
            Named.of("abortMultipartUpload", client -> client.abortMultipartUpload(CREDENTIALS, BUCKET, "key", "upload", null)),
            Named.of("completeMultipartUpload", client -> client.completeMultipartUpload(CREDENTIALS, BUCKET, "key", "upload", List.of(), null)),
            Named.of("listMultipartUploads", client -> client.listMultipartUploads(CREDENTIALS, BUCKET, null)),
            Named.of("uploadPart", client -> client.uploadPart(CREDENTIALS, BUCKET, "key", "upload", 1, null, content, 0, 1)),
            Named.of("listParts", client -> client.listParts(CREDENTIALS, BUCKET, "key", "upload", null))
        );
    }

    @ParameterizedTest
    @MethodSource("operations")
    void observationIsEndedWhenTheRequestCannotBeBuilt(Consumer<S3Client> operation) {
        assertObserved(operation, IllegalArgumentException.class);
    }

    @Test
    void s3ErrorOfTheContentWriterIsObserved() {
        var writer = mock(S3Client.ContentWriter.class);
        when(writer.length()).thenThrow(new S3ClientResponseException("source object is missing", 404));

        assertObserved(client -> client.putObject(CREDENTIALS, "bucket", "key", null, writer), S3ClientResponseException.class);
        assertObserved(client -> client.uploadPart(CREDENTIALS, "bucket", "key", "upload", 1, null, writer), S3ClientResponseException.class);
    }

    private static void assertObserved(Consumer<S3Client> operation, Class<? extends Exception> error) {
        var observation = mock(S3ClientObservation.class);
        when(observation.span()).thenReturn(Span.getInvalid());
        var telemetry = mock(S3ClientTelemetry.class);
        when(telemetry.observe(anyString(), anyString())).thenReturn(observation);
        var config = mock(S3ClientConfig.class);
        when(config.endpoint()).thenReturn("http://localhost:9000");
        when(config.addressStyle()).thenReturn(S3ClientConfig.AddressStyle.PATH);
        when(config.region()).thenReturn("us-east-1");
        var client = new KoraS3Client(mock(HttpClient.class), config, telemetry);

        assertThatThrownBy(() -> operation.accept(client)).isInstanceOf(error);

        verify(observation).observeError(any(error));
        verify(observation).end();
    }
}
