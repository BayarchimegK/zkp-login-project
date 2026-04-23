package zk;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api")
public class VerifyController {

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody String body) {

        RestTemplate rest = new RestTemplate();

        try {
            ResponseEntity<String> response =
                rest.postForEntity(
                    "http://localhost:5000/verify",
                    new HttpEntity<>(body, createHeaders()),
                    String.class
                );

            return ResponseEntity.ok(response.getBody());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Verifier error");
        }
    }

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}