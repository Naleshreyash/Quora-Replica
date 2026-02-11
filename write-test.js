import http from 'k6/http';
import { check, sleep } from 'k6';

// 1. Configuration: 100 Users trying to post 5000 questions total
export const options = {
  scenarios: {
    write_stress_test: {
      executor: 'shared-iterations',
      iterations: 1000,   // Stop after 5,000 creates
      vus: 11,           // 11 Concurrent writers
      maxDuration: '10m',
    },
  },
};

export default function () {
  const url = 'http://localhost:8080/api/questions/post';


  // 2. Dynamic Data Generation
  // We use __VU to ensure the 'author' is a valid user (IDs 1-100)
  const userId = __VU;
  const uniqueId = Date.now() + Math.random(); // Ensures unique title

  // Construct the JSON Payload based on your QuestionPostDto
  const payload = JSON.stringify({
    usrId: userId,
    title: `Load Test Question - ${uniqueId}`,
    description: "This is a stress test generated question body to test DB I/O.",
    topicIds: [1] // Assumes Topic ID 1 exists in your DB!
  });

  const params = {
    headers: {
      'Content-Type': 'application/json',
    },
  };

  // 3. Send the POST Request
  const res = http.post(url, payload, params);

  // 4. Verification
check(res, {
    // ACCEPT 200 OR 201
    'is created': (r) => r.status === 200 || r.status === 201,
    'write time < 500ms': (r) => r.timings.duration < 500,
  });

  // Write operations are heavier; realistic users don't spam.
  // But for stress testing, we keep the sleep short.
  sleep(1);
}