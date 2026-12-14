import database.MongoConnection;

public class Main {
            public static void main(String[] args) {

                String connectionString = "mongodb://localhost:27017";
                String databaseName = "document_storage";

                try (MongoConnection connection =
                             new MongoConnection(connectionString, databaseName)) {

                    System.out.println("MongoDB-anslutningen fungerar!");

                    System.out.println(
                            "Databas: " +
                                    connection.getDatabase().getName()
                    );

                } catch (Exception e) {
                    System.out.println("Kunde inte ansluta till MongoDB: "
                            + e.getMessage());
                }
            }
        }
