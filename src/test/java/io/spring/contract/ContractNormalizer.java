package io.spring.contract;

import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Replaces values that change from run to run with placeholders, after checking their format.
 *
 * <p>The format is asserted first, so a changed format (e.g. of a date) still fails a contract test
 * even though the value itself is not compared. Rules are applied by field name anywhere in the
 * tree; a {@code null} value is kept, since {@code null} is part of the contract.
 */
public final class ContractNormalizer {

  /** JWT in compact form: three base64url parts. */
  static final Pattern TOKEN =
      Pattern.compile("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$");

  /** Dates of the API: Joda {@code ISODateTimeFormat.dateTime().withZoneUTC()}. */
  static final Pattern API_TIMESTAMP =
      Pattern.compile("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z$");

  /** {@code timestamp} of the default Spring Boot error body: a {@code Date} written by Jackson. */
  static final Pattern ERROR_TIMESTAMP =
      Pattern.compile("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}\\+00:00$");

  static final Pattern UUID =
      Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

  /** A UUID inside a text, e.g. the comment id in a request path. */
  static final Pattern UUID_IN_TEXT =
      Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

  /** GraphQL cursors: {@code DateTimeCursor}, milliseconds since the epoch. */
  static final Pattern CURSOR = Pattern.compile("^\\d+$");

  private ContractNormalizer() {}

  /** Normalizes the tree in place and returns it. */
  public static JsonNode normalize(JsonNode node) {
    normalize(node, "$");
    return node;
  }

  private static void normalize(JsonNode node, String path) {
    if (node.isObject()) {
      ObjectNode object = (ObjectNode) node;
      List<String> names = new ArrayList<>();
      object.fieldNames().forEachRemaining(names::add);
      for (String name : names) {
        String fieldPath = path + "." + name;
        JsonNode value = object.get(name);
        JsonNode replaced = normalizeField(name, value, fieldPath);
        if (replaced != null) {
          object.set(name, replaced);
        } else {
          normalize(value, fieldPath);
        }
      }
    } else if (node.isArray()) {
      for (int i = 0; i < node.size(); i++) {
        normalize(node.get(i), path + "[" + i + "]");
      }
    }
  }

  /** Returns the replacement of a field value, or {@code null} to keep walking into it. */
  private static JsonNode normalizeField(String name, JsonNode value, String path) {
    if (value.isNull()) {
      return null;
    }
    switch (name) {
      case "token":
        return placeholder(value, TOKEN, "<token>", path);
      case "createdAt":
      case "updatedAt":
        return placeholder(value, API_TIMESTAMP, "<timestamp>", path);
      case "timestamp":
        return placeholder(value, ERROR_TIMESTAMP, "<timestamp>", path);
      case "id":
        return placeholder(value, UUID, "<id>", path);
      case "path":
        // the request path of the default Spring Boot error body; ids in it change per run
        return value.isTextual()
            ? TextNode.valueOf(UUID_IN_TEXT.matcher(value.textValue()).replaceAll("<id>"))
            : null;
      case "cursor":
        return value.isObject()
            ? restCursor(value, path)
            : placeholder(value, CURSOR, "<cursor>", path);
      case "startCursor":
      case "endCursor":
        return placeholder(value, CURSOR, "<cursor>", path);
      case "tags":
      case "tagList":
        return sorted(value, path);
      case "comments":
        // REST: an array without ORDER BY (CommentReadService.findByArticleId); its items are
        // normalized first, then sorted. GraphQL: a CommentsConnection object, walked as usual.
        if (!value.isArray()) {
          return null;
        }
        normalize(value, path);
        return sorted(value, path);
      default:
        return null;
    }
  }

  private static JsonNode placeholder(
      JsonNode value, Pattern format, String placeholder, String path) {
    if (!value.isTextual() || !format.matcher(value.textValue()).matches()) {
      fail(path + " = " + value + " does not match the format " + format.pattern());
    }
    return TextNode.valueOf(placeholder);
  }

  /**
   * {@code cursor} in REST: {@code ArticleData} and {@code CommentData} implement {@code Node} for
   * GraphQL paging, and Jackson serializes their {@code getCursor()} as {@code {"data":
   * <updatedAt>}}. The shape is kept, so that a change of it shows up in the golden files.
   */
  private static JsonNode restCursor(JsonNode value, String path) {
    if (value.size() != 1 || !value.has("data")) {
      fail(path + " = " + value + " is not {\"data\": <timestamp>}");
    }
    ObjectNode result = ((ObjectNode) value).deepCopy();
    result.set(
        "data", placeholder(value.get("data"), API_TIMESTAMP, "<timestamp>", path + ".data"));
    return result;
  }

  /**
   * {@code tags}, {@code tagList} and the REST {@code comments} have no {@code ORDER BY} in SQL:
   * their order is not part of the contract.
   */
  private static JsonNode sorted(JsonNode value, String path) {
    if (!value.isArray()) {
      fail(path + " = " + value + " is not an array");
    }
    List<JsonNode> items = new ArrayList<>();
    value.forEach(items::add);
    items.sort(Comparator.comparing(JsonNode::toString));
    ArrayNode result = ((ArrayNode) value).removeAll();
    items.forEach(result::add);
    return result;
  }
}
