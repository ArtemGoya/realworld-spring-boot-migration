package io.spring.graphql;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.server.webmvc.GraphQlHttpHandler;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

@Configuration
class GraphQlConfig {

  @Bean
  public GraphQlHttpHandler graphQlHttpHandler(
      WebGraphQlHandler webGraphQlHandler, JsonMapper jsonMapper) {
    JsonMapper graphQlJsonMapper =
        jsonMapper.rebuild().disable(DeserializationFeature.UNWRAP_ROOT_VALUE).build();
    JacksonJsonHttpMessageConverter converter =
        new JacksonJsonHttpMessageConverter(graphQlJsonMapper);
    return GraphQlHttpHandler.builder(webGraphQlHandler).messageConverter(converter).build();
  }
}
