export const environment = {
  production: false,
  // Spring Boot monolith (REST API + auth + file storage)
  apiUrl: 'http://localhost:8082/api',
  authUrl: 'http://localhost:8082/api/v1/auth',
  // FastAPI AI service (search, keywords, recommendations, summarize, autocomplete)
  aiUrl: 'http://localhost:8085/ai',
  // Moteur de recherche documentaire local (search-service)
  searchUrl: 'http://localhost:8086/api'
};
