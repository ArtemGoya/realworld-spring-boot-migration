package io.spring.contract;

import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.json.JSONException;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompare;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * Compares a normalized response with its golden file in {@code src/test/resources/contract/}.
 *
 * <p>A golden file holds the status and the body: {@code {"status": 422, "body": {...}}}. With the
 * environment variable {@code CONTRACT_RECORD=true} the response is written to the golden file only
 * when the file is missing or does not match it ({@code STRICT}), so a matching file keeps its
 * bytes and line endings; the test fails either way, so that record mode can never pass. Without it
 * a missing golden file is a failure. Golden files are recorded and reviewed by the developer only.
 */
public final class GoldenFiles {

  static final Path ROOT = Paths.get("src", "test", "resources", "contract");

  static final String RECORD_VARIABLE = "CONTRACT_RECORD";

  /** Own mapper, not the application's one: that one unwraps root values. */
  private static final ObjectMapper MAPPER =
      new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

  private GoldenFiles() {}

  /**
   * Asserts that the response matches the golden file {@code <name>.json}.
   *
   * @param name path of the golden file under {@code contract/}, without extension, e.g. {@code
   *     rest/users/register}; chosen explicitly, so that renaming a test does not orphan its file
   */
  public static void assertMatches(String name, int status, String body) {
    String actual = toJson(envelope(status, body));
    Path file = ROOT.resolve(name + ".json");
    if (isRecordMode()) {
      try {
        if (!Files.exists(file)
            || JSONCompare.compareJSON(read(file), actual, JSONCompareMode.STRICT).failed()) {
          write(file, actual);
          fail("Recorded " + file + ": review it, then run again without " + RECORD_VARIABLE);
        } else {
          fail("Unchanged " + file);
        }
      } catch (JSONException e) {
        throw new IllegalStateException("Invalid JSON in " + file, e);
      }
    }
    if (!Files.exists(file)) {
      fail("No golden file " + file + ": record it with " + RECORD_VARIABLE + "=true");
    }
    try {
      JSONAssert.assertEquals("Contract " + name, read(file), actual, JSONCompareMode.STRICT);
    } catch (JSONException e) {
      throw new IllegalStateException("Invalid JSON in " + file, e);
    }
  }

  static boolean isRecordMode() {
    return "true".equals(System.getenv(RECORD_VARIABLE));
  }

  /**
   * Builds the content of a golden file. An empty body (e.g. 401 from {@code HttpStatusEntryPoint})
   * becomes {@code null}, a body that is not JSON is kept as text.
   */
  static ObjectNode envelope(int status, String body) {
    ObjectNode envelope = MAPPER.createObjectNode();
    envelope.put("status", status);
    envelope.set("body", parseBody(body));
    return envelope;
  }

  private static JsonNode parseBody(String body) {
    if (body == null || body.isEmpty()) {
      return NullNode.getInstance();
    }
    JsonNode json;
    try {
      json = MAPPER.readTree(body);
    } catch (JsonProcessingException e) {
      return TextNode.valueOf(body);
    }
    return ContractNormalizer.normalize(json);
  }

  private static String toJson(JsonNode node) {
    try {
      return MAPPER.writeValueAsString(node) + "\n";
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String read(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot read " + file, e);
    }
  }

  private static void write(Path file, String content) {
    try {
      Files.createDirectories(file.getParent());
      Files.writeString(file, content);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot write " + file, e);
    }
  }
}
