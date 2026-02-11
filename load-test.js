

import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  scenarios: {
    // Name of the scenario
    my_fixed_request_test: {
      // Use the 'shared-iterations' executor to count total requests
      executor: 'shared-iterations',

      // Total requests you want to send across ALL users
      iterations: 20000,

      // Number of concurrent users trying to finish those 5000 requests
      vus: 1000,

      // Safety limit: if they take too long, force stop after 10 minutes
      maxDuration: '6m',
    },
  },
};

export default function () {
  const url = 'http://localhost:8080/api/feed?userId=1';
  
  const params = {
    headers: { 'Content-Type': 'application/json' },
  };

  const res = http.get(url, params);

  check(res, {
    'is status 200': (r) => r.status === 200,
    'response time < 200ms': (r) => r.timings.duration < 200,
  });

  // Optional: Sleep helps simulate real users, but slows down reaching 5000.
  // With sleep(1), 100 users doing 1 req/sec = ~50 seconds to finish 5000 reqs.
  sleep(1); 
}
