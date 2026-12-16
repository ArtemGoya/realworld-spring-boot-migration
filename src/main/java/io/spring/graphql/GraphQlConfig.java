package io.spring.graphql;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.server.webmvc.GraphQlHttpHandler;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

@Configuration
class GraphQlConfig {

  @Bean
  public GraphQlHttpHandler graphQlHttpHandler(
      WebGraphQlHandler webGraphQlHandler, ObjectMapper defaultObjectMapper) {
    ObjectMapper graphQlObjectMapper =
        defaultObjectMapper.copy().disable(DeserializationFeature.UNWRAP_ROOT_VALUE);
    MappingJackson2HttpMessageConverter converter =
        new MappingJackson2HttpMessageConverter(graphQlObjectMapper);
    return new GraphQlHttpHandler(webGraphQlHandler, converter);
  }
}
