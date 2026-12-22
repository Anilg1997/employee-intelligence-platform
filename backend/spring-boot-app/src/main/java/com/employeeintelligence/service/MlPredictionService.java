package com.employeeintelligence.api.service;

import com.employeeintelligence.api.dto.MlPredictionRequest;
import com.employeeintelligence.api.dto.MlPredictionResponse;
import com.employeeintelligence.api.dto.SalaryPredictionRequest;
import com.employeeintelligence.api.dto.SalaryPredictionResponse;
import com.employeeintelligence.api.dto.PerformancePredictionResponse;
import com.employeeintelligence.api.dto.PerformancePredictionRequest;
import com.employeeintelligence.api.dto.PromotionPredictionResponse;
import com.employeeintelligence.api.dto.PromotionPredictionRequest;
import com.employeeintelligence.api.exception.MlServiceException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import io.micrometer.core.instrument.MeterRegistry;
import static com.employeeintelligence.observability.MetricsSupport.increment;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Service
public class MlPredictionService {

    @Autowired(required = false)
    private MeterRegistry meterRegistry;

    private static final Set<String> PROMOTION_FEATURES = Set.of("Age", "BusinessTravel", "DailyRate", "Department", "DistanceFromHome", "Education", "EducationField", "EnvironmentSatisfaction", "Gender", "HourlyRate", "JobInvolvement", "JobLevel", "JobRole", "JobSatisfaction", "MaritalStatus", "MonthlyIncome", "MonthlyRate", "NumCompaniesWorked", "OverTime", "PercentSalaryHike", "PerformanceRating", "RelationshipSatisfaction", "StockOptionLevel", "TotalWorkingYears", "TrainingTimesLastYear", "WorkLifeBalance", "YearsAtCompany", "YearsInCurrentRole", "YearsSinceLastPromotion", "YearsWithCurrManager");
    private static final Set<String> PROMOTION_RULES = Set.of("tenure", "time_since_promotion", "performance", "level_headroom");

    private final RestClient restClient;
    private final HttpClient mlHttpClient;
    private final ObjectMapper objectMapper;
    private final URI mlServiceUri;
    private final Duration mlReadTimeout;

    @Autowired
    public MlPredictionService(
            @Value("${ml.service.url:http://127.0.0.1:8000}") String mlServiceUrl,
            @Value("${ml.service.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${ml.service.read-timeout-ms:5000}") int readTimeoutMs) {
        if (connectTimeoutMs <= 0 || readTimeoutMs <= 0) {
            throw new IllegalArgumentException("ML service timeouts must be positive");
        }
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(mlServiceUrl)
                .requestFactory(requestFactory)
                .build();
        this.mlHttpClient = httpClient;
        this.objectMapper = new ObjectMapper();
        this.mlServiceUri = URI.create(mlServiceUrl.replaceAll("/+$", "") );
        this.mlReadTimeout = Duration.ofMillis(readTimeoutMs);
    }

    // Constructor used for unit testing
    MlPredictionService(RestClient restClient) {
        this.restClient = restClient;
        this.mlHttpClient = null;
        this.objectMapper = null;
        this.mlServiceUri = null;
        this.mlReadTimeout = null;
    }

    private <T> T postJson(String path, Object body, Class<T> responseType) throws Exception {
        if (mlHttpClient == null) {
            return restClient.post().uri(path).contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(responseType);
        }
        byte[] payload = objectMapper.writeValueAsBytes(body);
        HttpRequest request = HttpRequest.newBuilder(URI.create(mlServiceUri + path))
                .timeout(mlReadTimeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(payload))
                .build();
        HttpResponse<String> response = mlHttpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new java.io.IOException("ML upstream returned " + response.statusCode() + ": " + response.body());
        }
        return objectMapper.readValue(response.body(), responseType);
    }

    public MlPredictionResponse predict(MlPredictionRequest request) {
        increment(meterRegistry, "platform.ml.requests", "model", "attrition");
        try {
            MlPredictionResponse response = postJson("/predict", request, MlPredictionResponse.class);
            validate(response);
            return response;
        } catch (Exception exception) {
            increment(meterRegistry, "platform.ml.failures", "model", "attrition", "reason", "upstream");
            throw new MlServiceException("Attrition prediction service unavailable", exception);
        }
    }

    private static void validate(MlPredictionResponse response) {
        if (response == null || !("Yes".equals(response.getAttrition_prediction())
                || "No".equals(response.getAttrition_prediction()))) {
            throw new MlServiceException("Invalid attrition prediction response", null);
        }
        Double probability = response.getAttrition_probability();
        Double threshold = response.getDecision_threshold();
        if (probability == null || !Double.isFinite(probability) || probability < 0 || probability > 1
                || threshold == null || !Double.isFinite(threshold) || threshold < 0 || threshold > 1
                || isBlank(response.getModel_version()) || isBlank(response.getDataset())
                || isBlank(response.getTraining_provenance()) || response.getLimitations() == null
                || response.getLimitations().stream().anyMatch(item -> item == null || item.isBlank())) {
            throw new MlServiceException("Invalid attrition prediction response metadata", null);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public SalaryPredictionResponse predictSalary(SalaryPredictionRequest request) {
        increment(meterRegistry, "platform.ml.requests", "model", "salary");
        try {
            SalaryPredictionResponse response = postJson("/predict/salary", request, SalaryPredictionResponse.class);
            validateSalary(response);
            return response;
        } catch (Exception exception) {
            increment(meterRegistry, "platform.ml.failures", "model", "salary", "reason", "upstream");
            throw new MlServiceException("Salary prediction service unavailable", exception);
        }
    }

    private static void validateSalary(SalaryPredictionResponse response) {
        if (response == null || response.getEstimated_monthly_income() == null
                || !Double.isFinite(response.getEstimated_monthly_income())
                || response.getEstimated_monthly_income() < 0 || isBlank(response.getModel_version())
                || isBlank(response.getAlgorithm()) || isBlank(response.getDataset())
                || isBlank(response.getTraining_provenance()) || response.getMetrics() == null
                || !response.getMetrics().keySet().equals(Set.of("validation", "test")) || response.getLimitations() == null
                || response.getLimitations().isEmpty()
                || response.getLimitations().stream().anyMatch(item -> item == null || item.isBlank())) {
            throw new MlServiceException("Invalid salary prediction response", null);
        }
        response.getMetrics().forEach((partition, values) -> {
            if (isBlank(partition) || values == null || !values.keySet().equals(Set.of("mae", "rmse", "r2"))
                    || values.values().stream().anyMatch(value -> value == null || !Double.isFinite(value))
                    || values.get("mae") < 0 || values.get("rmse") < 0 || values.get("r2") > 1) {
                throw new MlServiceException("Invalid salary prediction response metrics", null);
            }
        });
    }

    public PerformancePredictionResponse predictPerformance(PerformancePredictionRequest request) {
        increment(meterRegistry, "platform.ml.requests", "model", "performance");
        Set<String> expected = Set.of("Age", "BusinessTravel", "DailyRate", "Department", "DistanceFromHome", "Education", "EducationField", "EnvironmentSatisfaction", "Gender", "HourlyRate", "JobInvolvement", "JobLevel", "JobRole", "JobSatisfaction", "MaritalStatus", "MonthlyIncome", "MonthlyRate", "NumCompaniesWorked", "OverTime", "PercentSalaryHike", "RelationshipSatisfaction", "StockOptionLevel", "TotalWorkingYears", "TrainingTimesLastYear", "WorkLifeBalance", "YearsAtCompany", "YearsInCurrentRole", "YearsSinceLastPromotion", "YearsWithCurrManager");
        if (request == null || !request.features().keySet().equals(expected)) throw new MlServiceException("Invalid performance prediction request", null);
        try {
            PerformancePredictionResponse response = postJson("/predict/performance", request.features(), PerformancePredictionResponse.class);
            validatePerformance(response);
            return response;
        } catch (Exception exception) {
            increment(meterRegistry, "platform.ml.failures", "model", "performance", "reason", "upstream");
            throw new MlServiceException("Performance prediction service unavailable", exception);
        }
    }

    /** Compatibility adapter for callers that already hold a decoded feature map. */
    public PerformancePredictionResponse predictPerformance(Map<String, Object> request) {
        increment(meterRegistry, "platform.ml.requests", "model", "performance");
        try {
            PerformancePredictionResponse response = postJson("/predict/performance", request, PerformancePredictionResponse.class);
            validatePerformance(response);
            return response;
        } catch (Exception exception) {
            increment(meterRegistry, "platform.ml.failures", "model", "performance", "reason", "upstream");
            throw new MlServiceException("Performance prediction service unavailable", exception);
        }
    }

    private static void validatePerformance(PerformancePredictionResponse response) {
        if (response == null || response.getPerformance_prediction() < 1 || response.getPerformance_prediction() > 4
                || !Double.isFinite(response.getPerformance_probability()) || response.getPerformance_probability() < 0 || response.getPerformance_probability() > 1
                || response.getClass_probabilities() == null || response.getClass_probabilities().isEmpty()
                || response.getClass_probabilities().keySet().stream().anyMatch(k -> !Set.of("1", "2", "3", "4").contains(k))
                || response.getClass_probabilities().values().stream().anyMatch(v -> v == null || !Double.isFinite(v) || v < 0 || v > 1)
                || Math.abs(response.getClass_probabilities().values().stream().mapToDouble(Double::doubleValue).sum() - 1) > 1e-6
                || Math.abs(response.getPerformance_probability() - response.getClass_probabilities().getOrDefault(String.valueOf(response.getPerformance_prediction()), -1d)) > 1e-6
                || isBlank(response.getModel_version()) || isBlank(response.getAlgorithm()) || isBlank(response.getDataset()) || isBlank(response.getTraining_provenance())
                || response.getMetrics() == null || !response.getMetrics().keySet().equals(Set.of("validation", "test"))
                || response.getMetrics().values().stream().anyMatch(v -> v == null || !v.keySet().equals(Set.of("accuracy", "balanced_accuracy", "f1_macro")) || v.values().stream().anyMatch(x -> x == null || !Double.isFinite(x) || x < 0 || x > 1))
                || response.getLimitations() == null || response.getLimitations().isEmpty() || response.getLimitations().stream().anyMatch(x -> x == null || x.isBlank()))
            throw new MlServiceException("Invalid performance prediction response", null);
    }

    public PromotionPredictionResponse predictPromotion(PromotionPredictionRequest request) {
        if (request == null) throw new MlServiceException("Invalid promotion prediction request", null);
        return predictPromotion(request.features());
    }

    /** Compatibility adapter for callers that already hold a decoded feature map. */
    public PromotionPredictionResponse predictPromotion(Map<String, Object> request) {
        increment(meterRegistry, "platform.ml.requests", "model", "promotion");
        if (request == null || !request.keySet().equals(PROMOTION_FEATURES))
            throw new MlServiceException("Invalid promotion prediction request", null);
        try {
            PromotionPredictionResponse response = postJson("/predict/promotion", request, PromotionPredictionResponse.class);
            validatePromotion(response);
            return response;
        } catch (Exception exception) {
            increment(meterRegistry, "platform.ml.failures", "model", "promotion", "reason", "upstream");
            throw new MlServiceException("Promotion prediction service unavailable", exception);
        }
    }

    private static void validatePromotion(PromotionPredictionResponse response) {
        if (response == null || !("Ready".equals(response.getPromotion_prediction()) || "Not ready".equals(response.getPromotion_prediction()))
                || !Double.isFinite(response.getPromotion_probability()) || response.getPromotion_probability() < 0 || response.getPromotion_probability() > 1
                || !Double.isFinite(response.getRule_score()) || response.getRule_score() < 0 || response.getRule_score() > 1
                || !Double.isFinite(response.getDecision_threshold()) || response.getDecision_threshold() < 0 || response.getDecision_threshold() > 1
                || Math.abs(response.getPromotion_probability() - response.getRule_score()) > 1e-6
                || response.getRule_checks() == null || !response.getRule_checks().keySet().equals(PROMOTION_RULES)
                || response.getRule_checks().values().stream().anyMatch(value -> value == null)
                || Math.abs(response.getRule_score() - response.getRule_checks().values().stream().mapToInt(value -> value ? 1 : 0).average().orElse(-1)) > 1e-6
                || response.getPromotion_prediction().equals("Ready") != (response.getRule_score() >= response.getDecision_threshold())
                || isBlank(response.getModel_version()) || !"deterministic-business-rules".equals(response.getAlgorithm())
                || !"portfolio_demo_rule_target".equals(response.getTarget_type())
                || response.getLimitations() == null || response.getLimitations().isEmpty()
                || response.getLimitations().stream().anyMatch(item -> item == null || item.isBlank())
                || response.getLimitations().stream().noneMatch(item -> item.toLowerCase(java.util.Locale.ROOT).contains("not a calibrated probability")))
            throw new MlServiceException("Invalid promotion prediction response", null);
    }
}
