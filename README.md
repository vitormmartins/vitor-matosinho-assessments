# Vitor Matosinho — Candidate Assessments

## Overview

This repository contains my submission for the **Backend take-home** assessment. Only Assessment 1 was assigned for this stage, so only `backend-take-home/` is included.

| # | Assessment | Included | Location | Stack |
| - | ---------- | -------- | -------- | ----- |
| 1 | Backend take-home: `getAuthorHistory` | Yes | [`backend-take-home/`](./backend-take-home) | Java 17+, Maven, Jackson, JUnit 5 |

### Assessment 1: Backend take-home (`getAuthorHistory`)

- **Location:** [`backend-take-home/`](./backend-take-home)
- **Core deliverable:** `com.vitor.history.AuthorHistoryService#getAuthorHistory(String author)`
- **Behaviour:** Performs HTTP GET requests to the `article_users` and `articles` mock APIs, appends the author's non-blank `about` value, then fetches all article pages using `total_pages` and appends each non-blank `title` (falling back to `story_title`, skipping records where both are null/blank). Returns the accumulated `List<String>`.
- **Optional HTTP wrapper:** A thin `com.sun.net.httpserver.HttpServer` layer (`AuthorHistoryController` + `App`) is included to expose `GET /authors/{name}/history`. The required deliverable is the service function; the HTTP layer is an additional surface used for integration testing and demonstration.

`GET /authors/{name}/history` returns a JSON array of strings: the author's `about` (if non-blank) followed by every
article `title` (falling back to `story_title`, skipping records with neither), across all pages.

| Status | Case |
| ------ | ---- |
| 200 | history array |
| 400 | blank author |
| 404 | unknown path |
| 405 | non-GET method |
| 502 | upstream (jsonmock) failure |

## Local setup

Prerequisites: JDK 17+ and Maven 3.9+.

```
mvn test            # unit tests (upstream is faked via JsonFetcher; no network calls)
mvn exec:java       # starts on http://localhost:8080 (override with PORT env var)
curl http://localhost:8080/authors/epaga/history
```

## AI tools used

- **GitHub Copilot CLI** — model: `Claude Sonnet 5.5`.
  - Used for: initial project layout, service/controller/test scaffolding, README drafting.
  - Reviewed by: read every generated file, ran `mvn test` after each change, manually verified pagination and title fallback against the spec, and rewrote the controller error handling and tests where the generated code was too thin.

- **DeepSeek** 
  - Used for: independent review of the generated Java classes and tests, edge-case analysis, spec clarification (flat history output vs upstream pagination), and troubleshooting IntelliJ/Maven recognizing the nested `pom.xml`.
  - Reviewed by: applied suggestions selectively, re-ran `mvn test` after each change, and verified behaviour against the assessment requirements.

## Known limitations

- The required deliverable is `AuthorHistoryService.getAuthorHistory`.
  `AuthorHistoryController` and `App` are an optional thin HTTP wrapper added
  to demonstrate the “HTTP GET” reading literally and to integration-test the
  controller. They are not required by the spec.
- Pages are fetched sequentially; no parallel page fetching.
- Error handling: network and HTTP errors from the upstream API are wrapped in `UpstreamException` and returned as HTTP 502. There is no retry/backoff, and a failure on any page fails the whole call; partial history is not returned.
- No retries, caching, or rate limiting for the upstream API.
- `about` is placed first in the history list.
- If the users query returns multiple records, only the first is used.
- Duplicate article titles are preserved, since the spec says to add each record.
- Spaces in author names are encoded as `+` by `URLEncoder`; this matches the
  tests and the mock API, but some APIs require `%20`.

## Note on the recording

At the end of the recording, while checking the git remote, a GitHub Personal
Access Token embedded in the remote URL was briefly visible on screen. The
token was revoked immediately after the session and does not appear in the
repository or its history. Because the assessment prohibits editing the
recording, it was submitted unedited.

## Recording link
[Recording link](https://drive.google.com/file/d/1HJq21r1kdh3VEx9bIlU_7TH7YpjyTNYt/view?usp=sharing)
