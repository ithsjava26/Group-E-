# 🗃️ DocSearch – Group E

DocSearch is a Java command-line application that imports `.txt` and `.md` files, stores them in MongoDB and lets you search them in two ways: by **words** (full-text search) and by **meaning** (vector search). Redis makes repeated searches fast and keeps statistics and search history. The embedding model runs locally in Ollama, so no document ever leaves your computer.

```text
vsearch how do I cook spaghetti?

  1. cooking-pasta.md  (chunk 0)  similarity 0.881
     # Cooking Pasta Pasta is one of the simplest meals to cook, ...

Source: MongoDB, cache MISS (621 ms), saved in Redis cache for 300 s
```

The word "spaghetti" is not in that document. Vector search finds it because the meaning is close.

## Contents

1. [Getting started](#1-getting-started)
2. [Commands](#2-commands)
3. [How it works](#3-how-it-works)
4. [Design decisions](#4-design-decisions)
5. [Configuration](#5-configuration)
6. [Project structure](#6-project-structure)
7. [Error handling](#7-error-handling)
8. [Testing](#8-testing)
9. [Teamwork](#9-teamwork)
10. [Reflection](#10-reflection)

## 1. Getting started

**You need:** JDK 26, Maven, Docker Desktop and Git.

```bash
git clone https://github.com/ithsjava26/Group-E-.git
cd Group-E-
docker compose up -d
docker compose ps -a
```

Docker starts MongoDB, Redis and Ollama. The helper `ollama-pull` downloads the embedding model the first time. Wait until its status is `Exited (0)`.

Then run `cli.App` from IntelliJ IDEA, or:

```bash
mvn compile exec:java
```

Try it with our test documents:

```text
import testdata
search pasta
vsearch how do I cook spaghetti?
history
stats
exit
```

The first `vsearch` can take a few seconds, because MongoDB builds the vector index.

| Task | Command |
|---|---|
| Stop the services and keep the data | `docker compose down` |
| Stop the services and **delete all data**, including the model | `docker compose down -v` |

## 2. Commands

| Command | What it does |
|---|---|
| `import <path>` | Imports one file or a whole folder, including subfolders |
| `search <words>` | Full-text search. Use quotes for an exact phrase: `search "salted water"` |
| `vsearch <question>` | Vector search: finds text with a similar meaning |
| `history` | Shows the latest searches, newest first |
| `rerun <number>` | Runs a search from the history again |
| `stats` | Shows searches, cache hits and misses, imported files and chunks |
| `help` | Lists the commands |
| `exit` | Closes the application |

Every search shows where the result came from: **Redis cache (HIT)** or **MongoDB (MISS)**.

## 3. How it works

```mermaid
flowchart LR
    User --> CLI[CLI]
    CLI -->|import| Import[ImportService]
    CLI -->|search / vsearch| Search[SearchService]
    Import -->|text to vector| Ollama[Ollama]
    Import -->|documents and chunks| Mongo[(MongoDB)]
    Search -->|1. cached result?| Redis[(Redis)]
    Search -->|2. question to vector| Ollama
    Search -->|3. $text / $vectorSearch| Mongo
```

### Import

1. Find the files and check the format.
2. Read the text and calculate a SHA-256 hash of the content.
3. Compare the path and the hash with what is already in MongoDB.
4. Split the text into chunks and create one embedding per chunk.
5. Save the document and its chunks.

| Status | When |
|---|---|
| `IMPORTED` | New file |
| `UPDATED` | Same path, new content. The old chunks are replaced |
| `SKIPPED` | The file has not changed, or the format is not supported |
| `DUPLICATE` | The same content is already stored from another file |
| `FAILED` | Empty or unreadable file, or a service did not answer |

One bad file never stops the import of the rest of the folder.

### Search

- **Full-text** uses a MongoDB text index and `$text`. The result shows the file, a snippet around the match and the text score.
- **Vector search** turns the question into an embedding with the same model as the documents. MongoDB compares it with the stored chunks using `$vectorSearch` and returns the five best. The score is between 0 and 1.

### What is stored where

| MongoDB: the source of truth | Redis: fast and temporary |
|---|---|
| `documents`: file name, path, type, content, hash, timestamps | Search results, kept for 5 minutes (TTL) |
| `chunks`: document ID, file name, position, text, embedding | Embeddings of questions, kept for 1 hour (TTL) |
| Text index and vector index | Counters (`INCR`) and the latest 20 searches (`LPUSH` + `LTRIM`) |

If Redis is down, searching still works directly against MongoDB.

## 4. Design decisions

**Chunk size: 250 words with 30 words overlap.**
250 English words are roughly 325 tokens, and 30 words are 12 % overlap. That fits the recommended 300–500 tokens and 10–15 %. Our test documents are about 230–500 words with short sections, so each document becomes one to three chunks. A chunk is large enough to hold a complete idea and small enough to stay on one topic. The overlap means that a sentence on the border is not cut off from its context.

**Embedding model: `nomic-embed-text`.**
It runs locally, is small enough for a normal laptop and gives vectors with 768 numbers. Our test documents are in English, which suits the model.

**`$vectorSearch` instead of calculating in Java.**
Our first version loaded every embedding from MongoDB and compared them in Java. It worked with a few files, but every search had to move all vectors out of the database. After feedback from our teacher we moved the comparison into MongoDB, which now returns only the best matches.

**Cache keys with a version number.**
When an import changes something, we increase a version number in Redis with `INCR`. Old results are then never used again and disappear when their TTL ends.

**Embeddings before saving.**
A document is saved only after its embeddings are ready. If Ollama is down, the file is reported as `FAILED` and can be imported again. Before, it could be saved without chunks and then be skipped as "not changed" forever.

### Known limitations

- `vsearch` always returns the closest chunks, even when none of them is a good match. Look at the score.
- Deleting a file from disk does not delete it from MongoDB.
- PDF files are not supported.

## 5. Configuration

All settings are read by `AppConfig`. Set an environment variable to change a default value.

| Variable | Default |
|---|---|
| `MONGO_URI` | `mongodb://localhost:27017/?directConnection=true` |
| `MONGO_DATABASE` | `document_storage` |
| `REDIS_HOST` | `localhost` |
| `REDIS_PORT` | `6379` |
| `OLLAMA_URL` | `http://localhost:11434` |
| `OLLAMA_MODEL` | `nomic-embed-text` |
| `CHUNK_SIZE` | `250` (words) |
| `CHUNK_OVERLAP` | `30` (words) |

If you change the model or the chunk settings, remove the old data and import the documents again.

## 6. Project structure

| Package | Responsibility |
|---|---|
| `cli` | Starts the application, reads commands and prints results |
| `config` | Settings and their default values |
| `ingest` | Reads files, calculates hashes, splits text and runs the import |
| `database` | MongoDB connection, documents and chunks |
| `embedding` | Talks to Ollama |
| `search` | Full-text search, vector search and the flow around the cache |
| `cache` | Redis cache, counters and history |
| `model` | Records and enums shared by the other packages |
| `exception` | Our own exceptions |

**Technology:** Java 26, Maven, MongoDB Atlas Local, Redis 7, Ollama, Jedis, Jackson, JUnit 5, Docker Compose, GitHub Actions.

## 7. Error handling

All our exceptions extend `DocSearchException`, so the command loop can catch them in one place and show a short message instead of a stack trace. The application keeps running.

| Exception | Problem |
|---|---|
| `ImportException` | Wrong path, empty file or file that cannot be read |
| `StorageException` | MongoDB |
| `EmbeddingException` | Ollama |
| `CacheException` | Redis. Search continues without the cache |

## 8. Testing

```bash
docker compose up -d
mvn test
```

- **Unit tests** need no services: chunking, hashing, file reading, configuration, the command loop and how results are printed.
- **Integration tests** use the real MongoDB, Redis and Ollama from Docker, with temporary databases and keys that are removed afterwards.
- If the services are not running, most integration tests are **skipped**, not failed.
- **GitHub Actions** builds the project and runs the tests on every pull request. No services run there, so the integration tests must be run locally.

Our test documents are in `testdata/`: four texts on different topics, an exact copy, an empty file and a PDF. Together they show every import case except an updated file.

## 9. Teamwork

| Member | Main responsibility |
|---|---|
| **Najima** ([@Najima05](https://github.com/Najima05)) | MongoDB connection and repositories, file reading, hashing, import service, base exceptions, GitHub Actions, first version of this README |
| **Abbe** ([@Abdelrahmanasad](https://github.com/Abdelrahmanasad)) | Command-line interface, configuration, chunking, Ollama client, first version of vector search, test documents |
| **Oskar** ([@oskarferens](https://github.com/oskarferens)) | Project lead: planning, division of work and code review. Docker setup, Redis cache, counters and history, full-text search, search service, `$vectorSearch` |

**How we worked with Git**

- One branch per task, then a pull request to `main`.
- Pull requests were normally reviewed by another member, who asked for changes when something was missing.
- In the last days, GitHub Actions also checked that the project builds and the tests pass.

**Moments that shaped the project**

| What happened | What we did |
|---|---|
| We started with different Java versions and different `pom.xml` files | Agreed on one `pom.xml` before writing more code |
| Several branches were built on each other, and an old package came back after a merge | Najima noticed it and removed it. After that we started new branches from `main` |
| The import and the search were written by different people | Agreed on the exact field names in the `chunks` collection first, so the parts fitted together |
| A constructor changed, and the project would not compile after the merge although GitHub showed no conflict | Fixed it in the pull request before merging |
| Our teacher pointed out that vector search was inefficient | Replaced it with `$vectorSearch` |

## 10. Reflection

### Together

**What worked well**

- Everyone was available when someone needed help, and we solved problems together.
- Clear areas of responsibility made it easy to know who did what.
- Code review found real problems before they reached `main`.

**What we would do differently**

- Connect the parts earlier. Our chunks were not part of the import until the end, so vector search could not be tested for real until then.
- Agree on package names and shared records on day one.
- Always create a new branch from an updated `main`.

### Oskar

I led the project and was responsible for Redis and search.

The most important feedback we got

The problem our teacher found in our vector search was very important. In our first version, every new vsearch loaded all chunks and their embeddings from MongoDB into the application, and Java compared them with the question one by one.

I did not see this as a problem, because our application looked so small. With four documents and eight chunks, the answers were correct and came quickly. But the amount of data grows with every imported document. In a really large application, each search would move the whole chunks collection over the network and into memory, only to show five results.

Now MongoDB does this work with $vectorSearch and a vector index. The application sends the question as a vector and gets back only the five best matches, so it no longer has to carry the whole collection.

What I take with me is that "it works" and "it scales" are two different things. Next time I will ask early: what happens if we have a hundred thousand documents instead of four?

### Abbe

The development process went very smoothly. We encountered very few conflicts, even when working in parallel. We had a well-structured application plan in place before starting development, which helped us avoid any bottlenecks or dead ends throughout the development process.

### Najima

I believe the development process went very smoothly. Having a well-structured plan and a clear task list made it much easier to stay organized and manage our daily work. The tasks were mostly carried out independently, but I always appreciated being able to rely on the other group members for support and guidance when it came to planning, GitHub, or coding.

