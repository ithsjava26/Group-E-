package cli;

import cache.EmbeddingCache;
import cache.QueryHistory;
import cache.SearchCache;
import cache.StatsCounter;
import config.AppConfig;
import database.DocumentRepository;
import database.MongoConnection;
import database.ChunkRepository;
import embedding.OllamaEmbeddingClient;
import ingest.ContentHasher;
import ingest.FileReaderService;
import ingest.ImportService;
import model.SearchMode;
import redis.clients.jedis.JedisPooled;
import search.FullTextSearchService;
import search.SearchService;
import search.VectorSearchService;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class App {

    /** How long a search result stays in the Redis cache. Short enough to see it expire at the demo. */
    private static final int SEARCH_CACHE_TTL_SECONDS = 300;

    /** Query embeddings never change for the same model, so they can live longer. */
    private static final int EMBEDDING_CACHE_TTL_SECONDS = 3600;

    private static final int HISTORY_SIZE = 20;

    public static void main(String[] args) {
        AppConfig config = AppConfig.fromEnvironment(System.getenv());

        try (JedisPooled redis = new JedisPooled(config.redisHost(), config.redisPort());
             MongoConnection mongoConnection = new MongoConnection(config.mongoUri(), config.mongoDatabase())) {

            // Redis - counters, history and caches
            StatsCounter statsCounter = new StatsCounter(redis, "");
            QueryHistory queryHistory = new QueryHistory(redis, "", HISTORY_SIZE);
            SearchCache searchCache = new SearchCache(redis, "", SEARCH_CACHE_TTL_SECONDS);
            EmbeddingCache embeddingCache =
                    new EmbeddingCache(redis, "", config.ollamaModel(), EMBEDDING_CACHE_TTL_SECONDS);

            // Ollama - turns text into vectors (used by vector search, and by the import for chunks)
            OllamaEmbeddingClient embeddingClient = new OllamaEmbeddingClient(config.ollamaUrl(), config.ollamaModel());

            // MongoDB - import
            DocumentRepository documentRepository = new DocumentRepository(mongoConnection.getDatabase());
            FileReaderService fileReaderService = new FileReaderService();
            ContentHasher contentHasher = new ContentHasher();
            ChunkRepository chunkRepository = new ChunkRepository(mongoConnection.getDatabase());
            ImportService importService = new ImportService(fileReaderService, contentHasher, documentRepository,
                    chunkRepository, embeddingClient, config.chunkSize(), config.chunkOverlap());

            // Search - full text and vector, both through the Redis cache
            FullTextSearchService fullTextSearch = new FullTextSearchService(mongoConnection.getDatabase());
            VectorSearchService vectorSearch = new VectorSearchService(mongoConnection.getDatabase());
            SearchService searchService = new SearchService(
                    fullTextSearch::search,
                    embeddingClient::embed,
                    vectorSearch::search,
                    searchCache,
                    embeddingCache,
                    statsCounter,
                    queryHistory);

            Repl repl = new Repl(new BufferedReader(new InputStreamReader(System.in)), System.out);
            repl.register(new ImportCommand(importService, statsCounter, searchCache::invalidateAll));
            repl.register(new SearchCommand(searchService, SearchMode.FULLTEXT));
            repl.register(new SearchCommand(searchService, SearchMode.VECTOR));
            repl.register(new HistoryCommand(queryHistory));
            repl.register(new RerunCommand(searchService));
            repl.register(new ExportCommand(searchService::lastHit, documentRepository::findById));
            repl.register(new StatsCommand(statsCounter));
            repl.register(new HelpCommand(repl.commands()));
            repl.start();
        }
    }
}