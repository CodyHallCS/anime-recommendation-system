# AnimeMatch

AnimeMatch ranks anime using two signals from a viewer’s ratings: the genres they tend to enjoy and how closely a candidate’s synopsis resembles stories they liked or disliked. It also answers a different question without a profile: **What else has a story like this one?**

**Java 21 · Spring Boot · Spring Data JPA · PostgreSQL · JavaScript · JUnit**

| Discover | Title search |
| --- | --- |
| ![Discover page with covers for Gantz, Blood-C and Gungrave](docs/images/discover.png) | ![Search results for Naruto with genres and synopses](docs/images/search.png) |

Search the catalog, select a profile, and rate a few titles from 1 to 10. **My Ratings** lets you update or remove scores. **Recommendations** excludes titles you’ve already rated. **Similar Anime** ranks titles by synopsis alone.

[Ranking](#how-ranking-works) · [Local setup](#run-locally) · [REST API](#rest-api) · [Tests and evaluation](#tests-and-evaluation)

## How ranking works

The same story can be a good match for one viewer and a poor match for another. If a candidate has a cosine similarity of 0.6 to a show rated 10, that show contributes +1.8 to the semantic numerator. A rating of 4 contributes −1.8 instead.

1. **Genre preferences.** Each rating splits its weight evenly across the title’s genres. The engine pulls averages toward 7 when evidence is sparse, then averages the preferences for a candidate’s genres.
2. **Story similarity.** The engine compares 384-dimensional synopsis embeddings using cosine similarity. Each comparison is weighted by the viewer’s rating minus 7. The sum is divided by the total absolute rating deviation. A score of 7 contributes no semantic weight. If all scores are 7, the semantic component returns zero before normalization.
3. **Hybrid ranking.** The engine skips rated IDs, normalizes both signals, and gives them equal weight. It sorts the remaining titles by descending score and returns up to `topN` results.

```text
hybrid = 0.5 × ((genre − 1) / 9) + 0.5 × ((semantic + 1) / 2)
```

The score orders candidates. A hybrid score of 0.72 does not imply a 72% chance that the viewer will like a title.

## Architecture

```mermaid
flowchart TD
    UI["HTML, CSS and JavaScript"] -->|REST| API["Spring MVC controllers"]
    UI -->|Cover URLs| Covers["AniList GraphQL"]
    API --> Services["Catalog, user and rating services"]
    Services --> Repos["Spring Data JPA"]
    Repos --> DB[("PostgreSQL")]
    API --> Rec["Recommendation service"]
    Rec -->|Saved ratings| Data["Recommendation data service"]
    Data --> Repos
    Rec --> Hybrid["Hybrid engine"]
    Hybrid --> Genre["Genre engine"]
    Hybrid --> Semantic["Semantic engine"]
    Rec -->|Similar titles| Semantic
    Vectors["Precomputed embeddings"] --> Semantic
```

Spring Boot serves the frontend and API together. The catalog query fetches titles and genres in one join. At startup, the application indexes titles by ID in a hash map and loads precomputed [MiniLM](https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2) vectors. Ranking runs in Java without a Python runtime. Cover images are optional and fetched separately by the browser.

### Database

```mermaid
erDiagram
    USERS ||--o{ RATINGS : submits
    ANIME ||--o{ RATINGS : receives
    ANIME ||--o{ ANIME_GENRES : has
    GENRES ||--o{ ANIME_GENRES : groups
    USERS {
        bigint user_id PK
        varchar username UK
    }
    RATINGS {
        bigint user_id PK,FK
        int anime_id PK,FK
        int score
    }
    ANIME {
        int anime_id PK
        varchar title
        text synopsis
    }
    ANIME_GENRES {
        int anime_id PK,FK
        int genre_id PK,FK
    }
    GENRES {
        int genre_id PK
        varchar name UK
    }
```

The composite key on `ratings` gives each profile one score per title. Saving another score updates that row. The [PostgreSQL schema](database/schema.sql) also enforces the 1–10 range.

## Run locally

### Quick option without PostgreSQL

Open the Maven project in IntelliJ with JDK 21. Run `com.anime.diagnostics.EvaluationRunner` to compare genre and hybrid rankings using the five sample ratings. It prints evaluation metrics and benchmark timings. This console program reads JSON resources directly.

### Full web app

Use JDK 21, Maven 3.9.x, PostgreSQL, and the `psql` client. Run the commands below in PowerShell from the repository root.

**1. Build and test.** The tests use an in-memory H2 database.

```powershell
mvn clean package
$jar = "target/recommender-1.0-SNAPSHOT.jar"
```

If Maven is available only through IntelliJ, run **Maven → Lifecycle → clean**, then **package**. Set `$jar` in PowerShell as shown above.

**2. Prepare a fresh database.** Create a PostgreSQL login named `anime_app` with a password and an empty database named `anime_recommender` owned by that login. The default connection uses `localhost:5432`. Run the schema as the application user.

```powershell
psql -h localhost -U anime_app -d anime_recommender -v ON_ERROR_STOP=1 -f database/schema.sql
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Database password" -AsSecureString)).Password
```

Use the same terminal for the remaining commands. Hibernate schema creation is disabled for PostgreSQL. Keep the password out of source control.

**3. Import the catalog once.** The importer expects exactly **2,000 distinct anime IDs and 18 genres** in `src/main/resources/data/anime_catalog.json`. A smaller catalog will fail this validation. Use the matching `anime_embeddings.json` with the same anime IDs.

```powershell
java -jar $jar --spring.profiles.active=import-catalog --spring.main.web-application-type=none
```

Check the console for `CATALOG CHECK` and a successful exit before proceeding. The next launch reloads the newly populated catalog.

**4. Optionally seed a demo user.** This imports [five sample ratings](src/main/resources/data/sample_ratings.json) for `DemoUser`. The importer stops if that account already has different ratings.

```powershell
java -jar $jar --spring.profiles.active=import-ratings --spring.main.web-application-type=none
```

**5. Start the web app** without either import profile.

```powershell
java -jar $jar
```

Open [AnimeMatch](http://localhost:8080), choose **Select User → DemoUser**, and open **Recommendations**. If you skipped the sample import, create a profile and rate a title first.

> **Demo privacy:** Profile selection is shared and unauthenticated. Anyone with access to the application can view and change another profile’s ratings. Use an isolated database with synthetic data for public demos.

## REST API

The default base URL is `http://localhost:8080`. Ranking endpoints accept `topN` from 1 to 100 and default to 10.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/anime` | List the catalog |
| GET | `/api/anime/{animeId}` | Look up one title |
| GET | `/api/anime/search?title=naruto` | Search by case-insensitive substring |
| GET | `/api/anime/{animeId}/similar` | Find similar synopses, excluding the source |
| GET | `/users` | List profiles and IDs |
| POST | `/users` | Create a profile with `{"username":"DemoViewer"}` |
| GET | `/users/{userId}/ratings` | Retrieve saved scores |
| PUT | `/users/{userId}/ratings/{animeId}` | Create or update a rating with `{"score":9}` |
| DELETE | `/users/{userId}/ratings/{animeId}` | Remove a rating |
| POST | `/api/recommendations` | Rank from ratings supplied in the request |
| GET | `/users/{userId}/recommendations` | Rank from ratings stored in PostgreSQL |

### Try a ranking without creating a profile

With the web app running, submit two ratings from another PowerShell terminal. This request does not save either rating.

```powershell
$body = '{"ratings":[{"animeId":16498,"score":8},{"animeId":20,"score":9}]}'
$results = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/recommendations?topN=5" -ContentType "application/json" -Body $body
$results | ForEach-Object { [PSCustomObject]@{ Title = $_.anime.title; Score = $_.score } }
```

The response contains ranked `anime` and `score` pairs. Neither submitted ID should appear. Compare the result with [three titles similar to Attack on Titan](http://localhost:8080/api/anime/16498/similar?topN=3).

The [HTTP request collection](requests.http) includes invalid scores, duplicate IDs, missing users, and rating updates. Set the user IDs to match your local database before running write or delete requests.

## Tests and evaluation

Run `mvn test` to execute the suite. The verified build passed **83 tests** with zero failures, errors, or skips.

| Coverage | Tests |
| --- | ---: |
| Genre, semantic, hybrid, and evaluation engines | 61 |
| Database and user integration | 5 |
| Rating integration | 10 |
| Recommendation integration | 7 |

The integration tests use H2 in PostgreSQL compatibility mode. A fresh PostgreSQL import is a separate setup check.

**How good are the rankings?** The evaluation runner hides one rating of 8 or higher at a time, rebuilds the ranking from the remaining ratings, and records the hidden title’s position. Hit Rate@5 and Hit Rate@10 measure how often it returns near the top. Mean reciprocal rank averages the reciprocal of each position, rewarding a first-place result more than a fifth-place result.

Three of the five sample ratings qualify for this evaluation. One hit changes the reported hit rate by roughly 33 percentage points, so the sample illustrates the method without establishing accuracy across viewers. Similarity can also favor sequels, and the fixed midpoint of 7 may poorly represent viewers who use a different rating scale.

### Future work

- Compare the fixed baseline with a per-user baseline on a larger evaluation set.
- Measure how grouping seasons of the same series affects recommendation diversity.
- Add authentication and profile ownership checks before supporting private accounts.
