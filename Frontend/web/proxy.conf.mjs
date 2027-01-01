// The browser only talks to this dev server, which forwards /api to the API Gateway (so no CORS is needed).
// Another gateway address: set GATEWAY_URL before "npm start".
export default {
  '/api': { target: process.env.GATEWAY_URL ?? 'http://localhost:8080', changeOrigin: true },
};
