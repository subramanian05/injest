package com.example.injest.config;

import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.opensearch.action.bulk.BackoffPolicy;
import org.opensearch.action.bulk.BulkItemResponse;
import org.opensearch.action.bulk.BulkProcessor;
import org.opensearch.action.bulk.BulkRequest;
import org.opensearch.action.bulk.BulkResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestClient;
import org.opensearch.client.RestClientBuilder;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.common.unit.ByteSizeUnit;
import org.opensearch.common.unit.ByteSizeValue;
import org.opensearch.common.unit.TimeValue;
import org.apache.http.HttpHost;
import org.apache.http.client.CredentialsProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.Arrays;
import java.util.function.BiFunction;

@Configuration
public class OpenSearchConfig {

	@Value("${opensearch.host}") private String host;
	@Value("${opensearch.port:443}") private int port;
	@Value("${opensearch.scheme:https}") private String scheme;
	@Value("${opensearch.username}") private String username;
	@Value("${opensearch.password}") private String password;

	@Bean(destroyMethod = "close")
	public RestHighLevelClient openSearchClient() {
		CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
		credentialsProvider.setCredentials(AuthScope.ANY, new UsernamePasswordCredentials(username, password));

		RestClientBuilder builder = RestClient.builder(new HttpHost(host, port, scheme))
			.setCompressionEnabled(true)
			.setHttpClientConfigCallback(httpClientBuilder -> httpClientBuilder
				.setDefaultCredentialsProvider(credentialsProvider)
				.setMaxConnTotal(200)
				.setMaxConnPerRoute(100))
			.setRequestConfigCallback(requestConfigBuilder -> requestConfigBuilder
				.setConnectTimeout(10_000)
				.setSocketTimeout(60_000));

		return new RestHighLevelClient(builder);
	}

	@Bean(destroyMethod = "close")
	public BulkProcessor bulkProcessor(RestHighLevelClient client) {
		BulkProcessor.Listener listener = new BulkProcessor.Listener() {
			@Override public void beforeBulk(long id, BulkRequest request) { }
			@Override public void afterBulk(long id, BulkRequest request, BulkResponse response) {
				if (response.hasFailures()) {
					Arrays.stream(response.getItems())
						.filter(BulkItemResponse::isFailed)
						.forEach(item -> {
							// TODO: log item.getFailureMessage()
						});
				}
			}
			@Override public void afterBulk(long id, BulkRequest request, Throwable failure) {
				// TODO: log failure
			}
		};

		BiFunction<BulkRequest, RequestOptions, BulkResponse> consumer = (bulkRequest, options) -> {
			try { return client.bulk(bulkRequest, options); } catch (IOException e) { throw new RuntimeException(e); }
		};

		return BulkProcessor.builder(consumer, listener)
			.setBulkActions(3000)
			.setBulkSize(new ByteSizeValue(8, ByteSizeUnit.MB))
			.setConcurrentRequests(6)
			.setFlushInterval(TimeValue.timeValueSeconds(5))
			.setBackoffPolicy(BackoffPolicy.exponentialBackoff(TimeValue.timeValueMillis(200), 8))
			.build();
	}
}
