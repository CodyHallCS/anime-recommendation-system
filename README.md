# Anime Recommendation System

A Java 21 and Spring Boot application that answers two questions. Which shows have a similar story? Which shows might someone enjoy based on their ratings?

The **REST API** handles catalog browsing, search and similar titles. The **command-line demo** uses sample ratings to compare genre-based and hybrid recommendations. The personalized POST endpoint is still in development.

## Run locally

Use JDK 21 and Maven 3.9.x. From the folder containing `pom.xml`, run

```sh
mvn clean package
java -jar target/recommender-1.0-SNAPSHOT.jar
```

The build runs the test suite. Open [three shows similar to Attack on Titan](http://localhost:8080/api/anime/16498/similar?topN=3) in a browser. Each result contains an anime object and a cosine similarity score. Higher scores indicate closer synopsis matches.

For example, the included demo returns these matches for Attack on Titan.

| Rank | Title | Cosine similarity |
| --- | --- | ---: |
| 1 | Attack on Titan Season 2 | 0.5497 |
| 2 | Demon Slayer | 0.2844 |
| 3 | The Promised Neverland | 0.2573 |

In IntelliJ, open the Maven project and run `com.anime.AnimeApplication` to start the API. Run `com.anime.diagnostics.EvaluationRunner` separately to print the hybrid ranking, evaluation metrics and timings. Both use the included demo data. No database, Python runtime or API key is required.

## API

| GET request | Response |
| --- | --- |
| `/api/anime` | Full demo catalog |
| `/api/anime/16498` | One title by ID, or 404 for an unknown ID |
| `/api/anime/search?title=naruto` | Case-insensitive substring matches. Blank searches return an empty array |
| `/api/anime/16498/similar?topN=3` | Ranked neighbors excluding the requested title. The default is 10. Values outside 1–100 return 400 |

## How the ranking works

1. **Genre preferences.** A rating splits its weight equally between a title's genres. The engine pulls each genre average toward 7 when there are few observations.
2. **Semantic similarity.** The engine computes cosine similarity between 384-dimensional synopsis vectors. For personalized ranking, ratings above 7 increase the influence of similar titles and ratings below 7 push them down. A 7 contributes no semantic weight.
3. **Hybrid ranking.** The engine excludes rated titles, normalizes both scores and averages them with equal weights. Scores indicate ranking order, not a probability of enjoyment.

The API loads the catalog and embeddings once at startup. A hash map indexes titles by ID. Similarity queries scan the vectors and sort the candidates.

## Reproduce the demo

The development catalog contained 2,000 titles. This public snapshot includes 18 titles, original short descriptions and five illustrative ratings. It omits personal viewing history and the bulk data export. The included embeddings were generated with [all-MiniLM-L6-v2](https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2) using attention-mask mean pooling and L2 normalization.

To experiment, change a score from 1 to 10 in `src/main/resources/data/sample_ratings.json` and rerun `EvaluationRunner`. Use one entry per catalog ID. Compare the two top-ten lists and check that rated titles never appear.

## Testing and limitations

Run `mvn test` for the 61 engine tests. The CLI also runs leave-one-out evaluation. It hides each rating of 8 or higher in turn, then checks where the held-out title ranks. Hit Rate@5 and @10 count how often it appears near the top. Mean reciprocal rank rewards higher positions.

The small sample demonstrates the evaluation procedure. It cannot establish accuracy across users. Similar descriptions can favor sequels, and the fixed baseline of 7 assumes everyone uses the same rating scale.
