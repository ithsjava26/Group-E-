package cli;

import cache.QueryHistory;
import cache.StatsCounter;
import config.AppConfig;
import database.DocumentRepository;
import database.MongoConnection;
import ingest.ContentHasher;
import ingest.FileReaderService;
import ingest.ImportService;
import redis.clients.jedis.JedisPooled;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class App {
    public static void main(String[] args) {
        AppConfig config = AppConfig.fromEnvironment(System.getenv());

        try (JedisPooled redis = new JedisPooled(config.redisHost(), config.redisPort());
             MongoConnection mongoConnection = new MongoConnection(config.mongoUri(), config.mongoDatabase())) {

            StatsCounter statsCounter = new StatsCounter(redis, "");
            QueryHistory queryHistory = new QueryHistory(redis, "", 20);

            DocumentRepository documentRepository = new DocumentRepository(mongoConnection.getDatabase());

            FileReaderService fileReaderService = new FileReaderService();
            ContentHasher contentHasher = new ContentHasher();
            ImportService importService = new ImportService(fileReaderService, contentHasher, documentRepository);

            Repl repl = new Repl(new BufferedReader(new InputStreamReader(System.in)), System.out);
            repl.register(new ImportCommand(importService, statsCounter));
            repl.register(new StatsCommand(statsCounter));
            repl.register(new HistoryCommand(queryHistory));
            repl.register(new HelpCommand(repl.commands()));
            repl.start();
        }
    }
}