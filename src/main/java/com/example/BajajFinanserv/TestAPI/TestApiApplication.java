package com.example.BajajFinanserv.TestAPI;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootApplication
public class TestApiApplication implements CommandLineRunner {

    public static void main(String[] args) {
        SpringApplication.run(TestApiApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {

        RestTemplate rest = new RestTemplate();
        ObjectMapper mapper = new ObjectMapper();

        // ===========================================
        // STEP 1 — GENERATE WEBHOOK + ACCESS TOKEN
        // ===========================================
        String url = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

        String requestBody = """
                {
                  "name": "yaswanth bopparaju",
                  "regNo": "22BCE20211",
                  "email": "yaswanthbopparaju@gmail.com"
                }
                """;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response =
                rest.exchange(url, HttpMethod.POST, entity, String.class);

        JsonNode json = mapper.readTree(response.getBody());

        String webhookUrl = json.get("webhook").asText();
        String accessToken = json.get("accessToken").asText();

        System.out.println("Webhook  : " + webhookUrl);
        System.out.println("Token    : " + accessToken);


        // ===========================================
        // STEP 2 — SQL QUERY (MULTILINE FOR READABILITY)
        // ===========================================
        String sqlMultiLine = """
                WITH valid_payments AS (
                    SELECT 
                        p.emp_id,
                        p.amount,
                        p.payment_time
                    FROM payments p
                    WHERE EXTRACT(DAY FROM p.payment_time) != 1
                ),
                employee_salary AS (
                    SELECT 
                        e.emp_id,
                        e.first_name || ' ' || e.last_name AS employee_name,
                        e.dob,
                        e.department,
                        SUM(v.amount) AS total_salary
                    FROM employee e
                    JOIN valid_payments v ON e.emp_id = v.emp_id
                    GROUP BY e.emp_id, employee_name, e.dob, e.department
                ),
                ranked_salary AS (
                    SELECT
                        es.*,
                        d.department_name,
                        FLOOR(EXTRACT(YEAR FROM AGE(CURRENT_DATE, es.dob))) AS age,
                        ROW_NUMBER() OVER (PARTITION BY es.department ORDER BY es.total_salary DESC) AS rn
                    FROM employee_salary es
                    JOIN department d ON es.department = d.department_id
                )
                SELECT 
                    department_name AS DEPARTMENT_NAME,
                    total_salary AS SALARY,
                    employee_name AS EMPLOYEE_NAME,
                    age AS AGE
                FROM ranked_salary
                WHERE rn = 1
                ORDER BY department_name;
                """;

        // Convert multi-line SQL → single line before submitting
        String finalQuery = sqlMultiLine.replace("\n", " ")
                .replace("\r", " ")
                .replaceAll("\\s+", " ")
                .trim();


        // ===========================================
        // STEP 3 — SUBMIT FINAL QUERY (JSON SAFE)
        // ===========================================
        String submitUrl = "https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA";

        String requestJson = "{ \"finalQuery\": \"" + finalQuery + "\" }";

        HttpHeaders headers2 = new HttpHeaders();
        headers2.setContentType(MediaType.APPLICATION_JSON);
        headers2.set("Authorization", accessToken);

        HttpEntity<String> entity2 = new HttpEntity<>(requestJson, headers2);

        ResponseEntity<String> submitResponse =
                rest.exchange(submitUrl, HttpMethod.POST, entity2, String.class);

        System.out.println("\nSubmission Response:\n" + submitResponse.getBody());
    }
}
