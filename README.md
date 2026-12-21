# 🗃️DocSearch & Group E
DocSearch is a Java application that enables users to import, store and search text and Markdown documents. 
It uses MongoDB to manage document content and supports both full-text and semantic search to help users find relevant 
information. Redis handles caching, search history and application statistics, while Ollama generates embeddings locally.

## About the Project

DocSearch processes imported documents by reading their content, dividing it into smaller chunks and generating embeddings for semantic search. 
These chunks and their associated information are stored in MongoDB. When a user performs a search, the application can find 
relevant content through keyword matching or by comparing the meaning of the search query with stored embeddings.

The project also includes supporting functionality for handling duplicate documents, tracking application statistics, 
storing recent searches and caching search results to improve performance.

## 2. Features

The application is designed around the following functionality:

| Feature | Description |
|---|---|
| Document import | Import individual files or entire directories. |
| File support | Supports `.txt` and `.md` files. |
| File validation | Handles missing paths, unsupported formats and empty files. |
| Duplicate detection | Uses SHA-256 hashing to identify identical content. |
| Change detection | Identifies documents that have been modified. |
| Text chunking | Divides documents into smaller overlapping sections. |
| Embeddings | Generates numerical representations of text using Ollama. |
| Document storage | Stores original documents and chunks in MongoDB. |
| Full-text search | Finds documents based on matching words. |
| Semantic search | Finds relevant content based on meaning. |
| Search history | Keeps track of recent searches using Redis. |
| Caching | Stores frequently used search results and embeddings. |
| Statistics | Tracks searches, cache activity, imported files and chunks. |

## 3. Technologies

The project uses the following technologies:

| Technology | Purpose |
|---|---|
| Java 26 | Main programming language |
| Maven | Project and dependency management |
| MongoDB Atlas Local | Stores documents, chunks and embeddings |
| MongoDB Java Driver | Connects Java to MongoDB |
| Redis | Stores cached data, history and statistics |
| Jedis | Java client for Redis |
| Ollama | Runs the embedding model locally |
| nomic-embed-text | Generates text embeddings |
| Jackson | Handles JSON data |
| JUnit 5 | Unit and integration testing |
| Docker Compose | Runs the required services |
| Git and GitHub | Version control and collaboration |

## 4. How the System Works

DocSearch consists of several components that work together.

At a high level, the application follows two main processes: importing documents and searching through stored content.

### Document import

When a user imports a document, the application:

1. Finds the file or files at the provided path.
2. Checks whether the file format is supported.
3. Reads the file content.
4. Calculates a SHA-256 hash of the content.
5. Checks MongoDB for an existing document with the same file path or content hash.
6. Determines whether the document is new, unchanged, updated or duplicated.
7. Divides new or updated content into smaller chunks.
8. Generates embeddings for the chunks using Ollama.
9. Stores the document and its chunks in MongoDB.

### Document search

When a user performs a search, the application can use different search approaches.

**Full-text search**

Full-text search looks for matching words in stored document content. It is useful when the user knows which terms they are looking for.

**Semantic search**

Semantic search compares embeddings to find content with a similar meaning. It can return relevant results even when the query and document use different words.

Redis supports the search process by storing cached information, recent queries and statistics.

## 5. Document Processing

### File reading

The `FileReaderService` handles file discovery and reading.

It supports:

- Individual files.
- Directories and subdirectories.
- UTF-8 encoded text.
- `.txt` and `.md` formats.

Unsupported files are skipped, while missing paths and unreadable or empty files are handled through application exceptions.

### Hashing and duplicate detection

The application uses SHA-256 hashing to calculate a unique content hash for each document.

This makes it possible to identify changes and duplicates without comparing entire documents manually.

| Situation | Import status | Description |
|---|---|---|
| New document | `IMPORTED` | The document is imported. |
| Unchanged document | `SKIPPED` | The content has not changed. |
| Modified document | `UPDATED` | The existing document has changed. |
| Identical content at another path | `DUPLICATE` | The same content already exists. |
| Unsupported or empty file | `SKIPPED` / `FAILED` | The file is not imported. |

### Text chunking

Large documents are divided into smaller sections called chunks.

This makes it easier to generate embeddings and search through specific parts of a document.

The application uses configurable chunk settings:

| Setting | Default value |
|---|---:|
| Chunk size | 250 words |
| Chunk overlap | 30 words |

The overlap means that neighbouring chunks share some words. This helps preserve context when a sentence or topic continues across a chunk boundary.

### Embeddings

An embedding is a numerical representation of text.

DocSearch uses Ollama with the `nomic-embed-text` model to generate embeddings.

These embeddings allow the application to compare the meaning of document chunks and search queries.

## 6. Databases and Storage

### MongoDB

MongoDB is used to store the original documents and their processed chunks.

The application uses two main collections:

**`documents`**

Stores the original imported documents and their metadata, including:

- Document ID
- File name
- File path
- File type
- Original content
- Content hash
- Creation and update timestamps

**`chunks`**

Stores the smaller sections created from documents, including:

- Chunk ID
- Document ID
- File name
- Chunk index
- Text content
- Embedding vector

Each chunk is associated with its original document through its document ID.

### Redis

Redis is used to improve performance and keep track of application activity.

The application uses Redis for:

**Search cache**

Stores search results to avoid repeating the same search operations unnecessarily.

**Embedding cache**

Stores generated embeddings so that the same text does not need to be sent to Ollama repeatedly.

**Search history**

Stores recent search queries, making it possible to view and rerun previous searches.

**Statistics**

Tracks information such as:

- Total searches
- Cache hits
- Cache misses
- Imported files
- Imported chunks

## 7. Project Architecture

The project is divided into packages, with each package responsible for a specific area of the application.

| Package | Responsibility |
|---|---|
| `cli` | Handles user interaction and application commands. |
| `config` | Manages application configuration and environment variables. |
| `ingest` | Handles file reading, hashing, chunking and importing. |
| `database` | Handles MongoDB connections and document/chunk storage. |
| `embedding` | Communicates with Ollama to generate embeddings. |
| `search` | Handles full-text and semantic search functionality. |
| `cache` | Handles Redis caching, history and statistics. |
| `model` | Contains the application's records and enums. |
| `exception` | Contains custom exceptions and error handling. |

### Project structure

```text
src/
├── main/
│   ├── java/
│   │   ├── cache/
│   │   ├── cli/
│   │   ├── config/
│   │   ├── database/
│   │   ├── embedding/
│   │   ├── exception/
│   │   ├── ingest/
│   │   ├── model/
│   │   └── search/
│   │
│   └── resources/
│
└── test/
    └── java/
```

## 8. Getting Started

### Requirements

Make sure the following tools are installed:

- Java JDK 26
- Maven
- Docker with Docker Compose
- Git

The application also requires MongoDB, Redis and Ollama.

### 1. Clone the repository

```bash
git clone https://github.com/ithsjava26/Group-E-.git
cd Group-E-
```

### 2. Start the services

If the project uses the included Docker Compose configuration, start the services with:

```bash
docker compose up -d
```

This starts the configured MongoDB, Redis and Ollama services.

### 3. Download the embedding model

If the model has not already been downloaded, run:

```bash
ollama pull nomic-embed-text
```

### 4. Build the project

```bash
mvn clean package
```

### 5. Run the application

Run the application's entry point, `cli.App`, using the configured run configuration in IntelliJ IDEA.

Make sure MongoDB, Redis and Ollama are available before running functionality that depends on them.

## 9. Configuration

Application settings are managed through the `AppConfig` record.

The configuration supports environment variables and default values.

| Variable | Default value | Description |
|---|---|---|
| `MONGO_URI` | `mongodb://localhost:27017/?directConnection=true` | MongoDB connection string |
| `MONGO_DATABASE` | `document_storage` | Database name |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `OLLAMA_URL` | `http://localhost:11434` | Ollama server URL |
| `OLLAMA_MODEL` | `nomic-embed-text` | Embedding model |
| `CHUNK_SIZE` | `250` | Maximum words per chunk |
| `CHUNK_OVERLAP` | `30` | Overlapping words between chunks |

The configuration validates values such as port numbers, chunk size and overlap to prevent invalid settings from being used.

## 10. Error Handling

The application uses custom exceptions to handle errors in a structured way.

The exception package contains:

| Exception | Responsibility |
|---|---|
| `DocSearchException` | Base exception for application-specific errors. |
| `ImportException` | Handles errors related to importing and reading files. |
| `StorageException` | Handles database-related errors. |
| `EmbeddingException` | Handles errors related to embedding generation. |
| `CacheException` | Handles Redis and caching errors. |

This structure makes it easier to identify where an error occurs and handle it without unnecessarily stopping the entire application.

## 11. Testing

Testing is an important part of the development process.

The project uses JUnit 5 to test individual components and verify that the application behaves as expected.

Areas suitable for testing include:

- Configuration and validation.
- File discovery and reading.
- SHA-256 hashing.
- Chunking and overlap.
- Embedding generation.
- Vector similarity calculations.
- MongoDB document and chunk storage.
- Redis statistics and search history.
- Import handling and duplicate detection.

Run the tests with Maven:

```bash
mvn test
```

To build the project and run its tests:

```bash
mvn clean verify
```

Tests that require MongoDB, Redis or Ollama need the corresponding services to be available.

## 12. Teamwork and Project responsibilities

The project was developed by three team members and the work was divided into four main project parts aswell as other mini parts:

| Project part | Responsible member |
|---|---|
| Part 1 | Najima |
| Part 2 | Abbe |
| Part 3 | Oskar |
| Part 4 – Test material | Oskar |

The team collaborated throughout the development process and helped each other when questions or technical problems came up.

### Package responsibilities

| Package | Contributor |
|---|---|
| `cache` | Oskar |
| `cli` | Oskar / ABBE|
| `config` | ABBE |
| `database` | Najima |
| `embedding` | ABBE|
| `exception` | Najima / Oskar |
| `ingest` | Najima / ABBE|
| `model` | Najima|
| `search` | Oskar|

## 13. Reflection

### What worked well?

Overall, the collaboration within the group worked well and it was fun working together..

Some of the things that worked particularly well were:

- Everyone was available when someone needed help.
- We communicated and discussed problems together.
- We shared ideas and helped each other find solutions.
- The division of responsibilities made it easier to focus on different parts of the project.
- Feedback from team members helped us reflect on our implementations and improve our work. 
- Oskar was particularly good at providing feedback, which was valuable throughout the development process.



### What Have We Learned?

Throughout this project, we gained valuable experience in developing a larger Java application and working with multiple 
technologies together. We learned how to structure an application, manage and store documents in MongoDB, use Redis for 
caching, and process files through techniques such as content hashing, chunking and embeddings.

We also gained a better understanding of how full-text and semantic search work, as well as the importance of exception 
handling, validation and testing when building a reliable application.

In addition to the technical knowledge, we learned how important communication, planning and early integration are when 
working as a team. We experienced how regular discussions and feedback can help solve problems and keep development moving forward.



### What could have been improved?


### What would we do differently next time?