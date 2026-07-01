package pl.inero.seatech.uploads.boundary.services;

import lombok.extern.java.Log;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.config.FeaturesConfig;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;

import java.io.*;
import java.net.URI;
import java.util.List;

@Log
@Service
public class FileStorageService {
    private final S3Client s3Client;
    private final AppProperties appProperties;
    private final FeaturesConfig featuresConfig;

    public FileStorageService(AppProperties appProperties, FeaturesConfig featuresConfig) {
        this.appProperties = appProperties;
        this.featuresConfig = featuresConfig;

        s3Client = featuresConfig.getDocuments().isEnableDocumentUpload() ? initializeS3Client() : null;
    }

    private S3Client initializeS3Client() {
        AwsCredentials credentials = AwsBasicCredentials.create(appProperties.getBucketAccessKey(), appProperties.getBucketSecretKey());

        return S3Client.builder()
                .endpointOverride(URI.create(appProperties.getBucketEndpoint()))
                .region(Region.of(appProperties.getBucketRegion()))
                .credentialsProvider(() -> credentials)
                .forcePathStyle(true)
                .build();
    }

    private void validateFeatureEnabled() {
        if (!featuresConfig.getDocuments().isEnableDocumentUpload()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "feature.document-upload.disabled");
        }
    }

    public void uploadFile(String key, InputStream inputStream, long contentLength) {
        validateFeatureEnabled();
        s3Client.putObject(builder -> builder.bucket(appProperties.getBucketName()).key(key).build(),
                RequestBody.fromInputStream(inputStream, contentLength));
    }

    public void deleteFile(String key) {
        validateFeatureEnabled();
        s3Client.deleteObject(builder -> builder.bucket(appProperties.getBucketName()).key(key).build());
    }

    public InputStream downloadFile(String bucketKey) {
        validateFeatureEnabled();
        return s3Client.getObject(
                builder -> builder.bucket(appProperties.getBucketName()).key(bucketKey).build()
        );
    }

    public void deleteDirectory(String s) {
        validateFeatureEnabled();
        if (StringUtils.isBlank(s)) {
            return;
        }

        String prefix;
        if (s.endsWith("/")) {
            prefix = s;
        } else {
            prefix = s + "/";
        }

        List<ObjectIdentifier> listedObjects =
                s3Client.listObjectsV2(listBuilder -> listBuilder
                        .bucket(appProperties.getBucketName())
                        .prefix(prefix)
                )
                .contents()
                .stream()
                .map(s3Object -> ObjectIdentifier.builder().key(s3Object.key()).build())
                .toList();

        if (listedObjects.isEmpty()) {
            return;
        }

        s3Client.deleteObjects(builder -> builder
                .bucket(appProperties.getBucketName())
                .delete(deleteBuilder -> deleteBuilder.objects(listedObjects))
        );
    }
}
