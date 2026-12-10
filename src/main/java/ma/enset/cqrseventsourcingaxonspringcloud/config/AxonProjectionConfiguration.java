package ma.enset.cqrseventsourcingaxonspringcloud.config;

import org.axonframework.config.ConfigurerModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** A tracking processor can project past events after a new read model is introduced. */
@Configuration
public class AxonProjectionConfiguration {
    @Bean
    ConfigurerModule accountProjectionTracking() {
        return configurer -> configurer.eventProcessing(
                processing -> processing.registerTrackingEventProcessor("account-projections"));
    }
}
