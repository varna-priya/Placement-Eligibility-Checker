# Placement Eligibility Checker - Backend API

## Description
* RESTful API web service handling business logic, user authentication, and placement criteria evaluation.

## Live Deployment Links
* **API Base URL:** https://placement-eligibility-checker-3nno.onrender.com
* **Frontend App:** https://meek-platypus-67d1f0.netlify.app

## Tech Stack
* Java 17 & Spring Boot
* Spring Data JPA & Hibernate
* MySQL (Cloud hosted on Aiven)
* Render (Web Service Deployment)

## Key Features
* Secure REST API endpoints
* Automated eligibility evaluation logic
* CORS configured via WebConfig for frontend integration

## Resume scanning

Set `GEMINI_API_KEY` on the backend. The default model is `gemini-3.1-flash-lite`.
Set `GEMINI_MODEL` to use a different Gemini model that supports structured output.

The apply endpoint returns `submitted: true` only after saving the application.
If the evaluation does not meet the submission rule, the response includes
feedback and `submitted: false`. If Gemini is unavailable or returns an invalid
result, the endpoint returns HTTP `503` with a retry message and `submitted: false`.

## Hosting Note
* Backend runs on Render's free tier. Server enters sleep mode during inactivity, leading to a 50–90 second cold start on the first request.
