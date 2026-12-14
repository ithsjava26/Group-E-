import database.MongoConnection;
import org.bson.Document;

public class Main {
            public static void main(String[] args) {

                String connectionString = "mongodb://localhost:27017";
                String databaseName = "document_storage";

                try (MongoConnection connection =
                             new MongoConnection(connectionString, databaseName)) {

                    connection.getDatabase().runCommand(new Document("ping", 1));

                    IO.println("MongoDB-anslutningen fungerar!");

                    IO.println(
                            "Databas: " +
                                    connection.getDatabase().getName()
                    );

                } catch (Exception e) {
                    IO.println("Kunde inte ansluta till MongoDB: "
                            + e.getMessage());
                }
            }
        }
