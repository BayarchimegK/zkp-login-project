package zk.controller;

import zk.entity.UserEntity;
import zk.entity.Nullifier;
import zk.repository.UserRepo;
import zk.repository.NullifierRepo;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.boot.web.client.RestTemplateBuilder;
// removed unused import DataIntegrityViolationException
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin("*")
public class VerifyController {

    private final UserRepo userRepo;
    private final NullifierRepo nullifierRepo;

    private final RestTemplate rest = new RestTemplateBuilder()
            .setConnectTimeout(Duration.ofSeconds(3))
            .setReadTimeout(Duration.ofSeconds(10))
            .build();

    private static final Logger log = LoggerFactory.getLogger(VerifyController.class);

    @Value("${zk.verifier-url}")
    private String verifierUrl;

    // Keycloak integration removed — backend will return a simple success response

    @PostMapping("/zk-login")
    @Transactional
    public ResponseEntity<?> zkLogin(@RequestBody Map<String, Object> body) {

        try {
            log.debug("Incoming zkLogin body: {}", body);
            // 1️⃣ Verify proof
            log.info("Calling verifier at {}", verifierUrl);
            ResponseEntity<Map> verifyRes;
            try {
                HttpHeaders vheaders = new HttpHeaders();
                vheaders.setContentType(MediaType.APPLICATION_JSON);
                String vtoken = System.getenv().getOrDefault("VERIFY_BEARER_TOKEN", "");
                if (!vtoken.isBlank()) vheaders.setBearerAuth(vtoken);

                // Ensure publicSignals are sent as plain decimal strings to the verifier
                Map<String, Object> vbody = new HashMap<>(body);
                Object psObj = body.get("publicSignals");
                if (psObj instanceof List) {
                    List<?> ps = (List<?>) psObj;
                    List<String> psStrings = ps.stream().map(Object::toString).collect(Collectors.toList());
                    vbody.put("publicSignals", psStrings);
                }

                HttpEntity<Map<String, Object>> vreq = new HttpEntity<>(vbody, vheaders);
                verifyRes = rest.postForEntity(verifierUrl, vreq, Map.class);
                log.debug("Verifier response: status={}, body={}", verifyRes.getStatusCode(), verifyRes.getBody());
            } catch (Exception ex) {
                log.error("Error calling verifier {}: {}", verifierUrl, ex.toString());
                return ResponseEntity.status(502).body(Map.of("success", false, "error", "Verifier unavailable"));
            }

            if (verifyRes.getBody() == null) {
                return ResponseEntity.status(500).body(Map.of("success", false, "error", "Verifier error"));
            }

            Boolean valid = (Boolean) verifyRes.getBody().get("valid");

            if (valid == null || !valid) {
                return ResponseEntity.status(401).body(Map.of("success", false, "error", "Invalid proof"));
            }

            // 2️⃣ Extract signals safely
            List<?> rawSignals = (List<?>) body.get("publicSignals");

            if (rawSignals == null || rawSignals.size() < 2) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Invalid signals"));
            }

            String identityHash = rawSignals.get(0).toString();
            String nullifierHash = rawSignals.get(1).toString();

            // 3️⃣ Check user
            Optional<UserEntity> userOpt =
                    userRepo.findByIdentityHash(identityHash);

            if (userOpt.isEmpty()) {
                return ResponseEntity.status(401).body(Map.of("success", false, "error", "User not found"));
            }

            // 4️⃣ Replay protection — check before insert to avoid DB constraint exception
            if (nullifierRepo.existsByNullifierHash(nullifierHash)) {
                log.warn("Nullifier already exists - possible replay for {}", nullifierHash);
                return ResponseEntity.status(401).body(Map.of("success", false, "error", "Replay attack"));
            }

            Nullifier n = new Nullifier();
            n.setNullifierHash(nullifierHash);
            nullifierRepo.saveAndFlush(n);

            // 6️⃣ Return success (Keycloak integration removed)
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "username", userOpt.get().getUsername()
            ));

        } catch (Exception e) {
            log.error("zkLogin error", e);
            return ResponseEntity.status(500).body(Map.of("success", false, "error", "Server error"));
        }
    }

    // Keycloak-related token exchange and direct-grant removed

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of("status", "ok"));
    }
}