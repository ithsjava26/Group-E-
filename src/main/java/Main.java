import database.MongoConnection;
import org.bson.Document;

public class Main {
            public static void main(String[] args) {

                String connectionString = "mongodb://localhost:27017/?directConnection=true";
                String databaseName = "document_storage";

                try (MongoConnection connection =
                             new MongoConnection(connectionString, databaseName)) {

                    connection.getDatabase().runCommand(new Document("ping", 1));

                    IO.println("The MongoDB connection is working!");

                    IO.println(
                            "Database: " +
                                    connection.getDatabase().getName()
                    );

                } catch (Exception e) {
                    IO.println("Could not connect to MongoDB: "
                            + e.getMessage());
                }
            }
        }
