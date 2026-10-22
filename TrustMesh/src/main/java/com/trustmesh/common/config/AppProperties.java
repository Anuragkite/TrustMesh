package com.trustmesh.common.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@ConfigurationProperties(prefix = "trustmesh")
@Validated
public record AppProperties(
        @NotBlank String timezone,
        Jwt jwt,
        Storage storage,
        Alerts alerts,
        Risk risk,
        Cors cors
) {
    public record Jwt(
            @NotBlank String secret,
            @Positive int expiryMinutes
    ) {}

    public record Storage(
            String type,
            String localDir,
            String s3Bucket,
            String s3Region,
            int presignMinutes
    ) {}

    public record Alerts(
            int dueSoonDays,
            String cron
    ) {}

    public record Risk(
            int highAvgDelayDays,
            int mediumAvgDelayDays,
            int highOnTimeBelowPercent,
            int mediumOnTimeBelowPercent,
            double disputedShareWarning,
            int disputedMinContracts
    ) {}

    public record Cors(
            List<String> allowedOrigins
    ) {}
}