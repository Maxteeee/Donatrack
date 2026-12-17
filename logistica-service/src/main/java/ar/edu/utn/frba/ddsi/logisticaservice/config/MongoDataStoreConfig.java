package ar.edu.utn.frba.ddsi.logisticaservice.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dev.morphia.Datastore;
import dev.morphia.Morphia;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MongoDataStoreConfig {

    @Value("${mongodb.uri}")
    private String mongoUri;

    @Value("${mongodb.database}")
    private String databaseName;

    @Bean
    public MongoClient mongoClient() {
        return MongoClients.create(mongoUri);
    }

    @Bean
    public Datastore datastore(MongoClient mongoClient) {
        dev.morphia.config.MorphiaConfig config =
                dev.morphia.config.MorphiaConfig.load()
                        .database(databaseName)
                        .packages(
                                List.of(
                                        "ar.edu.utn.frba.ddsi.logisticaservice.models.entities",
                                        "ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo"))
                        .applyIndexes(true);

        return Morphia.createDatastore(mongoClient, config);
    }
}
