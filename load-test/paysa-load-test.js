import http from 'k6/http';
import { check } from 'k6';
import { uuidv4 } from 'https://jslib.k6.io/k6-utils/1.4.0/index.js';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const WALLET_ID = __ENV.WALLET_ID || '00000000-0000-0000-0000-000000000001';
const MERCHANT_ID = __ENV.MERCHANT_ID || '00000000-0000-0000-0000-000000000002';

export const options = {
  scenarios: {
    sustained_payment_load: {
      executor: 'ramping-arrival-rate',
      startRate: 500,
      timeUnit: '1s',
      preAllocatedVUs: 500,
      maxVUs: 1000,
      stages: [
        { target: 2000, duration: '30s' },
        { target: 5000, duration: '60s' },
        { target: 5000, duration: '60s' },
        { target: 0, duration: '20s' },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<250'],
  },
};

export default function () {
  const payload = JSON.stringify({
    walletId: WALLET_ID,
    merchantId: MERCHANT_ID,
    amount: 10.00,
    method: 'WALLET',
    description: 'Load test INR transaction',
  });

  const params = {
    headers: {
      'Content-Type': 'application/json',
      'Idempotency-Key': `k6-${uuidv4()}`,
      'X-Client-Id': 'k6-benchmark',
    },
  };

  const res = http.post(`${BASE_URL}/api/v1/payments`, payload, params);
  check(res, {
    'status is 200 or 201 or 429': (r) => r.status === 200 || r.status === 201 || r.status === 429,
  });
}
