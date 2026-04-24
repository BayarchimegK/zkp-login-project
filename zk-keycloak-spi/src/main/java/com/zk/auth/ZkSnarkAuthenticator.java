package com.zk.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ZkSnarkAuthenticator implements Authenticator {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void authenticate(AuthenticationFlowContext context) {

        try {
            String proofStr = context.getHttpRequest()
                    .getDecodedFormParameters()
                    .getFirst("proof");

            String signalsStr = context.getHttpRequest()
                    .getDecodedFormParameters()
                    .getFirst("signals"); // ⚠️ match frontend

            // ✅ Parse JSON
            Map<String, Object> proof =
                    mapper.readValue(proofStr, Map.class);

            List<String> signals =
                    mapper.readValue(signalsStr, List.class);

            // ✅ Call gateway
            Map<String, Object> res = callGateway(proof, signals);

            if (res == null || !(Boolean) res.get("valid")) {
                context.failure(AuthenticationFlowError.INVALID_CREDENTIALS);
                return;
            }

            // ✅ Extract identity (or commitment)
            String identityHash = (String) res.get("identityHash");

            // ✅ Find user
            UserModel user = context.getSession().users()
                    .searchForUserByUserAttributeStream(
                            context.getRealm(),
                            "identityHash",
                            identityHash
                    )
                    .findFirst()
                    .orElse(null);

            if (user == null) {
                context.failure(AuthenticationFlowError.UNKNOWN_USER);
                return;
            }

            // ✅ Success
            context.setUser(user);
            context.success();

        } catch (Exception e) {
            e.printStackTrace();
            context.failure(AuthenticationFlowError.INTERNAL_ERROR);
        }
    }

    private Map<String, Object> callGateway(
            Map<String, Object> proof,
            List<String> signals
    ) throws Exception {

        String defaultUrl = "http://192.168.0.12:8081/api/verify-proof";
        String gateway = System.getenv().getOrDefault("VERIFY_GATEWAY_URL", defaultUrl);

        System.out.println("[ZkSnarkAuthenticator] calling verifier gateway: " + gateway);

        URL url = new URL(gateway);

        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);

        Map<String, Object> body = new HashMap<>();
        body.put("proof", proof);
        body.put("publicSignals", signals);

        String json = mapper.writeValueAsString(body);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(json.getBytes());
        }

        int code = conn.getResponseCode();
        System.out.println("[ZkSnarkAuthenticator] verifier response code: " + code);

        InputStream is = null;
        if (code >= 200 && code < 300) {
            is = conn.getInputStream();
        } else {
            is = conn.getErrorStream();
            if (is == null) {
                System.out.println("[ZkSnarkAuthenticator] verifier returned code " + code + " with no body.");
                return null;
            }
        }

        try (InputStream in = is) {
            Map<String, Object> resp = mapper.readValue(in, Map.class);
            System.out.println("[ZkSnarkAuthenticator] verifier response body: " + mapper.writeValueAsString(resp));
            return resp;
        }
    }

    @Override public void action(AuthenticationFlowContext context) {}
    @Override public boolean requiresUser() { return false; }
    @Override public boolean configuredFor(KeycloakSession s, RealmModel r, UserModel u) { return true; }
    @Override public void setRequiredActions(KeycloakSession s, RealmModel r, UserModel u) {}
    @Override public void close() {}
}