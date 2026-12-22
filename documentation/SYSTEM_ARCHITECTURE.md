# System Architecture

The application uses a modular monolith with React as the SPA frontend and Spring Boot as the REST API. JPA entities are separated by authentication, patient, records, consent and emergency modules. PostgreSQL is the production database; H2 is used by the local development profile.
