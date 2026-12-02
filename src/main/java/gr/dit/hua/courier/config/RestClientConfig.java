package gr.dit.hua.courier.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Configures the HTTP client used by the Courier Service
 * for outgoing requests such as delivery callbacks.
 */
@Configuration
public class RestClientConfig {

    /**
     * Creates the configuration class.
     */
    public RestClientConfig() {
    }

    /**
     * Provides a RestClient builder with connection and response timeouts.
     *
     * @return builder used to create configured RestClient instances
     */
    @Bean
    public RestClient.Builder restClientBuilder() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        // Maximum time allowed to establish the connection.
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        // Maximum time allowed while waiting for the response.
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        return RestClient.builder().requestFactory(requestFactory);
    }
}