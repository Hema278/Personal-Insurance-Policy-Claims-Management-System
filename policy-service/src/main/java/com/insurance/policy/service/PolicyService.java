package com.insurance.policy.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.insurance.policy.client.CustomerClient;
import com.insurance.policy.entity.Policy;
import com.insurance.policy.entity.PolicyQuote;
import com.insurance.policy.dto.CreateQuoteRequest;
import com.insurance.policy.dto.InsuranceProductDto;
import com.insurance.policy.dto.PolicyQuoteResponse;
import com.insurance.policy.dto.PurchasePolicyRequest;
import com.insurance.policy.dto.PurchasePolicyResponse;
import com.insurance.policy.repository.PolicyRepository;
import com.insurance.policy.repository.PolicyQuoteRepository;

import feign.FeignException;

@Service
public class PolicyService {

    private static final String QUOTE_STATUS_GENERATED = "GENERATED";
    private static final String QUOTE_STATUS_PURCHASED = "PURCHASED";
    private static final String POLICY_STATUS_ACTIVE = "ACTIVE";

    private final PolicyRepository repository;
    private final PolicyQuoteRepository policyQuoteRepository;
    private final CustomerClient customerClient;
    private final Map<String, ProductConfig> products;

    public PolicyService(PolicyRepository repository,
                         PolicyQuoteRepository policyQuoteRepository,
                         CustomerClient customerClient) {
        this.repository = repository;
        this.policyQuoteRepository = policyQuoteRepository;
        this.customerClient = customerClient;
        this.products = createDemoProducts();
    }

    public List<InsuranceProductDto> getProducts() {
        return products.values().stream()
                .map(ProductConfig::toDto)
                .toList();
    }

    @Transactional
    public PolicyQuoteResponse createQuote(
            CreateQuoteRequest request,
            String authorization) {

        Long authenticatedCustomerId = resolveAuthenticatedCustomerId(authorization);

        if (!authenticatedCustomerId.equals(request.customerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Customer ID must match authenticated user");
        }

        validateCustomerExists(request.customerId(), authorization);

        ProductConfig product = products.get(request.productId());
        if (product == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid product ID");
        }

        if (request.coverageAmount().compareTo(product.minCoverageAmount()) < 0
                || request.coverageAmount().compareTo(product.maxCoverageAmount()) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Coverage amount must be within product limits");
        }

        BigDecimal estimatedPremium = request.coverageAmount()
                .multiply(product.premiumRate())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);

        PolicyQuote quote = new PolicyQuote();
        quote.setQuoteId("Q-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        quote.setCustomerId(request.customerId());
        quote.setProductId(product.productId());
        quote.setProductName(product.name());
        quote.setCoverageAmount(request.coverageAmount());
        quote.setEstimatedPremium(estimatedPremium);
        quote.setAssumptions(product.assumptions());
        quote.setExpiresAt(expiresAt);
        quote.setStatus(QUOTE_STATUS_GENERATED);

        PolicyQuote saved = policyQuoteRepository.save(quote);

        return toQuoteResponse(saved);
    }

    @Transactional
    public PurchasePolicyResponse purchasePolicy(
            PurchasePolicyRequest request,
            String authorization) {

        Long authenticatedCustomerId = resolveAuthenticatedCustomerId(authorization);

        PolicyQuote quote = policyQuoteRepository.findByQuoteId(request.quoteId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Quote not found"));

        if (!authenticatedCustomerId.equals(quote.getCustomerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Quote does not belong to authenticated customer");
        }

        if (QUOTE_STATUS_PURCHASED.equalsIgnoreCase(quote.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This quote has already been used to purchase a policy");
        }

        if (quote.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quote is expired");
        }

        validateCustomerExists(authenticatedCustomerId, authorization);

        Policy policy = new Policy();
        policy.setCustomerId(authenticatedCustomerId);
        policy.setPolicyNumber(generatePolicyNumber());
        policy.setPolicyType(quote.getProductName());
        policy.setPremiumAmount(quote.getEstimatedPremium());
        policy.setStartDate(LocalDate.now());
        policy.setEndDate(LocalDate.now().plusYears(1));
        policy.setStatus(POLICY_STATUS_ACTIVE);

        Policy savedPolicy = repository.save(policy);

        quote.setStatus(QUOTE_STATUS_PURCHASED);
        quote.setUsedAt(LocalDateTime.now());
        policyQuoteRepository.save(quote);

        return new PurchasePolicyResponse(
                savedPolicy.getId(),
                savedPolicy.getPolicyNumber(),
                savedPolicy.getCustomerId(),
                savedPolicy.getPolicyType(),
                savedPolicy.getPremiumAmount(),
                savedPolicy.getStartDate(),
                savedPolicy.getEndDate(),
                savedPolicy.getStatus(),
                "SUCCESS",
                quote.getQuoteId());
    }

    // Staff-only legacy create endpoint retained for compatibility.
    public Policy createPolicy(Policy policy, String authorization) {

        requireStaff(authorization);

        validateCustomerExists(policy.getCustomerId(), authorization);

        if (repository.existsByPolicyNumber(
                policy.getPolicyNumber())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Policy number already exists");
        }

        if (!policy.getEndDate()
                .isAfter(policy.getStartDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date must be after start date");
        }

        policy.setId(null);

        return repository.save(policy);
    }

    public List<Policy> getAllPolicies(String authorization) {
        requireStaff(authorization);
        return repository.findAll();
    }

    public Policy getPolicyById(Long id, String authorization) {

        Policy policy = getPolicyById(id);

        Long customerId = tryResolveCustomerId(authorization);
        if (customerId != null && !customerId.equals(policy.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return policy;
    }

    public List<Policy> getMyPolicies(String authorization) {
        Long customerId = resolveAuthenticatedCustomerId(authorization);
        return repository.findByCustomerId(customerId);
    }

    // Internal lookup
    public Policy getPolicyById(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Policy not found"));
    }

    // Get Policies By Customer ID
    public List<Policy> getPoliciesByCustomerId(
            Long customerId,
            String authorization) {

        Long authenticatedCustomerId = tryResolveCustomerId(authorization);
        if (authenticatedCustomerId != null
                && !authenticatedCustomerId.equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return repository.findByCustomerId(customerId);
    }

    // Update Policy
    public Policy updatePolicy(
            Long id, Policy details, String authorization) {

        requireStaff(authorization);

        validateCustomerExists(details.getCustomerId(), authorization);

        Policy policy = getPolicyById(id);

        if (!details.getEndDate()
                .isAfter(details.getStartDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date must be after start date");
        }

        if (!policy.getPolicyNumber()
                .equals(details.getPolicyNumber())
                && repository.existsByPolicyNumber(
                        details.getPolicyNumber())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Policy number already exists");
        }

        policy.setCustomerId(details.getCustomerId());
        policy.setPolicyNumber(details.getPolicyNumber());
        policy.setPolicyType(details.getPolicyType());
        policy.setPremiumAmount(details.getPremiumAmount());
        policy.setStartDate(details.getStartDate());
        policy.setEndDate(details.getEndDate());
        policy.setStatus(details.getStatus());

        return repository.save(policy);
    }

    // Delete Policy
    public void deletePolicy(Long id, String authorization) {

        requireStaff(authorization);

        Policy policy = getPolicyById(id);

        repository.delete(policy);
    }

    private String generatePolicyNumber() {
        String policyNumber;

        do {
            policyNumber = "POL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (repository.existsByPolicyNumber(policyNumber));

        return policyNumber;
    }

    private void requireStaff(String authorization) {
        try {
            customerClient.getAuthenticatedUser(authorization);
        } catch (FeignException.Forbidden ex) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Staff access is required");
        } catch (FeignException.Unauthorized ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required");
        } catch (FeignException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to validate staff access");
        }
    }

    private Long tryResolveCustomerId(String authorization) {
        try {
            return resolveAuthenticatedCustomerId(authorization);
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode() == HttpStatus.FORBIDDEN
                    || ex.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                return null;
            }
            throw ex;
        }
    }

    private Long resolveAuthenticatedCustomerId(String authorization) {
        try {
            return customerClient.getMyProfile(authorization).getId();
        } catch (FeignException.Forbidden ex) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Customer authentication is required");
        } catch (FeignException.Unauthorized ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required");
        } catch (FeignException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to validate customer authentication");
        }
    }

    private PolicyQuoteResponse toQuoteResponse(PolicyQuote quote) {
        return new PolicyQuoteResponse(
                quote.getQuoteId(),
                quote.getCustomerId(),
                quote.getProductId(),
                quote.getProductName(),
                quote.getCoverageAmount(),
                quote.getEstimatedPremium(),
                quote.getAssumptions(),
                quote.getExpiresAt());
    }

    private Map<String, ProductConfig> createDemoProducts() {
        Map<String, ProductConfig> result = new LinkedHashMap<>();

        result.put("HEALTH_BASIC", new ProductConfig(
                "HEALTH_BASIC",
                "Health Shield Basic",
                BigDecimal.valueOf(50000),
                BigDecimal.valueOf(500000),
                BigDecimal.valueOf(1.20),
                "Hospitalization and day-care expenses up to selected sum insured",
                List.of("Pre-existing illness waiting period", "Cosmetic procedures", "Dental unless accidental"),
                "Premium estimate uses a flat 1.20% of selected coverage",
                "Pricing assumes no add-ons and standard risk profile"));

        result.put("TERM_LIFE", new ProductConfig(
                "TERM_LIFE",
                "Term Life Protect",
                BigDecimal.valueOf(200000),
                BigDecimal.valueOf(2500000),
                BigDecimal.valueOf(0.65),
                "Life cover payout up to selected sum assured",
                List.of("Suicide exclusion first year", "Fraudulent disclosure", "Lapsed premium payments"),
                "Premium estimate uses a flat 0.65% of selected coverage",
                "Quote assumes non-smoker and no medical loading"));

        result.put("MOTOR_STANDARD", new ProductConfig(
                "MOTOR_STANDARD",
                "Motor Secure Standard",
                BigDecimal.valueOf(100000),
                BigDecimal.valueOf(1500000),
                BigDecimal.valueOf(2.15),
                "Own damage and third-party liability within policy terms",
                List.of("Normal wear and tear", "Driving without valid license", "Alcohol/drug influence"),
                "Premium estimate uses a flat 2.15% of selected coverage",
                "Quote assumes private usage and no NCB adjustments"));

        result.put("HOME_SAFE", new ProductConfig(
                "HOME_SAFE",
                "Home Safe Cover",
                BigDecimal.valueOf(150000),
                BigDecimal.valueOf(3000000),
                BigDecimal.valueOf(0.90),
                "Structure and contents cover up to selected insured value",
                List.of("War and nuclear risks", "Intentional damage", "Vacant home beyond policy limits"),
                "Premium estimate uses a flat 0.90% of selected coverage",
                "Quote assumes standard construction and city risk zone"));

        return result;
    }

    private void validateCustomerExists(Long customerId, String authorization) {
        try {
            customerClient.getCustomerById(customerId, authorization);
        } catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid customer ID: customer not found");
        } catch (FeignException.Forbidden ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Customer validation failed: customer-service returned 403 FORBIDDEN");
        } catch (FeignException.Unauthorized ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Customer validation failed: customer-service returned 401 UNAUTHORIZED");
        } catch (FeignException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Customer validation failed: customer-service returned " + ex.status());
        }
    }

    private record ProductConfig(
            String productId,
            String name,
            BigDecimal minCoverageAmount,
            BigDecimal maxCoverageAmount,
            BigDecimal premiumRate,
            String coverageLimits,
            List<String> exclusions,
            String premiumInformation,
            String assumptions) {

        private InsuranceProductDto toDto() {
            return new InsuranceProductDto(
                    productId,
                    name,
                    minCoverageAmount,
                    maxCoverageAmount,
                    premiumInformation,
                    coverageLimits,
                    exclusions);
        }
    }
}