package io.spring.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class ContractNormalizerTest {

  private final ObjectMapper mapper = new JsonMapper();

  private JsonNode normalize(String json) throws Exception {
    return ContractNormalizer.normalize(mapper.readTree(json));
  }

  private JsonNode json(String json) throws Exception {
    return mapper.readTree(json);
  }

  @Test
  void should_replace_volatile_values_with_placeholders() throws Exception {
    JsonNode actual =
        normalize(
            "{\"user\": {\"token\": \"aGVhZA.Ym9keQ.c2ln\"},"
                + " \"article\": {\"id\": \"0b6e0c9a-6f0e-4e3a-9a3e-6c1b2f7a1d2e\","
                + " \"createdAt\": \"2026-12-12T10:15:30.123Z\", \"updatedAt\": null},"
                + " \"edges\": [{\"cursor\": \"1765534530123\"}]}");

    assertEquals(
        json(
            "{\"user\": {\"token\": \"<token>\"},"
                + " \"article\": {\"id\": \"<id>\", \"createdAt\": \"<timestamp>\","
                + " \"updatedAt\": null}, \"edges\": [{\"cursor\": \"<cursor>\"}]}"),
        actual);
  }

  @Test
  void should_accept_the_timestamp_format_of_the_spring_boot_error_body() throws Exception {
    JsonNode actual = normalize("{\"timestamp\": \"2026-12-12T10:15:30.123Z\"}");

    assertEquals(json("{\"timestamp\": \"<timestamp>\"}"), actual);
  }

  @Test
  void should_replace_ids_in_the_path_of_the_spring_boot_error_body() throws Exception {
    JsonNode actual =
        normalize("{\"path\": \"/articles/a-slug/comments/0b6e0c9a-6f0e-4e3a-9a3e-6c1b2f7a1d2e\"}");

    assertEquals(json("{\"path\": \"/articles/a-slug/comments/<id>\"}"), actual);
  }

  @Test
  void should_fail_when_a_date_changes_its_format() {
    assertThrows(
        AssertionFailedError.class, () -> normalize("{\"createdAt\": \"2026-12-12T10:15:30Z\"}"));
    assertThrows(
        AssertionFailedError.class,
        () -> normalize("{\"createdAt\": \"2026-12-12T10:15:30.123+00:00\"}"));
  }

  @Test
  void should_keep_the_shape_of_the_rest_cursor() throws Exception {
    JsonNode actual = normalize("{\"cursor\": {\"data\": \"2026-12-12T10:15:30.123Z\"}}");

    assertEquals(json("{\"cursor\": {\"data\": \"<timestamp>\"}}"), actual);
    assertThrows(
        AssertionFailedError.class, () -> normalize("{\"cursor\": {\"data\": \"1765534530123\"}}"));
    assertThrows(
        AssertionFailedError.class,
        () -> normalize("{\"cursor\": {\"data\": \"2026-12-12T10:15:30.123Z\", \"x\": 1}}"));
  }

  @Test
  void should_normalize_and_sort_rest_comments_but_walk_graphql_comments() throws Exception {
    JsonNode rest =
        normalize(
            "{\"comments\": [{\"id\": \"0b6e0c9a-6f0e-4e3a-9a3e-6c1b2f7a1d2e\", \"body\": \"b\"},"
                + " {\"id\": \"1c7f1d0b-7a1f-4f4b-8b4f-7d2c3a8b2e3f\", \"body\": \"a\"}]}");
    JsonNode graphql =
        normalize(
            "{\"comments\": {\"edges\": [{\"cursor\": \"2\", \"node\": {\"body\": \"b\"}},"
                + " {\"cursor\": \"1\", \"node\": {\"body\": \"a\"}}]}}");

    assertEquals(
        json(
            "{\"comments\": [{\"id\": \"<id>\", \"body\": \"a\"},"
                + " {\"id\": \"<id>\", \"body\": \"b\"}]}"),
        rest);
    assertEquals(
        json(
            "{\"comments\": {\"edges\": [{\"cursor\": \"<cursor>\", \"node\": {\"body\": \"b\"}},"
                + " {\"cursor\": \"<cursor>\", \"node\": {\"body\": \"a\"}}]}}"),
        graphql);
  }

  @Test
  void should_sort_tags_but_keep_the_order_of_other_arrays() throws Exception {
    JsonNode actual =
        normalize("{\"tags\": [\"b\", \"a\"], \"tagList\": [\"d\", \"c\"], \"x\": [2, 1]}");

    assertEquals(
        json("{\"tags\": [\"a\", \"b\"], \"tagList\": [\"c\", \"d\"], \"x\": [2, 1]}"), actual);
  }
}
