package com.marantech.maranai;

import com.marantech.maranai.ai.GeminiClient;
import com.marantech.maranai.ai.SpecialistRouter;
import com.marantech.maranai.data.Models;
import com.marantech.maranai.integrations.IntegrationCatalog;
import com.marantech.maranai.security.ConfirmationGate;
import com.marantech.maranai.security.SecureKeyStore;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * JVM unit tests verifying MARAN AI's core logic, safety gates, catalog, and Gemini parsing.
 */
public class MaranCoreUnitTest {

    @Test
    public void confirmationGate_blocksRiskyTools() {
        assertTrue(ConfirmationGate.requiresConfirmation("send_external_message", false));
        assertTrue(ConfirmationGate.requiresConfirmation("prepare_order_or_booking", false));
        assertTrue(ConfirmationGate.requiresConfirmation("delete_memory", false));
        assertTrue(ConfirmationGate.requiresConfirmation("share_content", false));
        assertFalse(ConfirmationGate.requiresConfirmation("save_memory", false));
        assertFalse(ConfirmationGate.requiresConfirmation("list_tasks", true));
        assertTrue(ConfirmationGate.requiresConfirmation("open_device_setting", true));
        assertFalse(ConfirmationGate.requiresConfirmation("open_device_setting", false));
    }

    @Test
    public void integrationCatalog_containsAll25RequestedServices() {
        List<Models.AppIntegration> catalog = IntegrationCatalog.createCatalog();
        assertEquals(25, catalog.size());

        List<String> required = Arrays.asList(
                "Instagram", "WhatsApp Business", "Telegram", "Discord",
                "Gmail", "Calendar", "Drive", "Maps", "Photos", "YouTube",
                "Notion", "Slack", "GitHub", "Google Tasks",
                "Spotify", "YouTube Music",
                "Zomato", "Swiggy", "Blinkit", "BigBasket", "Zepto",
                "Uber", "Rapido", "MakeMyTrip", "BookMyShow"
        );
        for (String name : required) {
            assertNotNull("Missing integration: " + name,
                    IntegrationCatalog.findByNameOrId(catalog, name));
        }
    }

    @Test
    public void geminiClient_parsesFunctionCallAndOutputText() throws Exception {
        String sample = "{"
                + "\"id\":\"int_123\","
                + "\"status\":\"completed\","
                + "\"usage\":{\"total_tokens\":42},"
                + "\"steps\":["
                + "{\"type\":\"function_call\",\"id\":\"fc_1\",\"name\":\"save_memory\",\"arguments\":{\"category\":\"Preference\",\"key\":\"city\",\"value\":\"Chennai\"}},"
                + "{\"type\":\"model_output\",\"content\":[{\"type\":\"text\",\"text\":\"Saved your preference.\"}]}"
                + "]}";

        GeminiClient.InteractionResponse r = GeminiClient.parseResponse(sample);
        assertEquals("int_123", r.id);
        assertEquals(42, r.totalTokens);
        assertEquals(1, r.functionCalls.size());
        assertEquals("save_memory", r.functionCalls.get(0).name);
        assertEquals("Chennai", r.functionCalls.get(0).arguments.getString("value"));
        assertEquals("Saved your preference.", r.text);
    }

    @Test
    public void geminiClient_parsesGoogleSearchCitations() throws Exception {
        String sample = "{"
                + "\"id\":\"int_456\","
                + "\"status\":\"completed\","
                + "\"steps\":["
                + "{\"type\":\"google_search_call\",\"arguments\":{\"queries\":[\"MARAN AI\"]}},"
                + "{\"type\":\"google_search_result\",\"result\":[{\"title\":\"Example\",\"url\":\"https://example.com\"}]},"
                + "{\"type\":\"model_output\",\"content\":[{\"type\":\"text\",\"text\":\"Summary ready.\"}]}"
                + "]}";

        GeminiClient.InteractionResponse r = GeminiClient.parseResponse(sample);
        assertEquals(1, r.searchQueries.size());
        assertEquals(1, r.citations.size());
        assertTrue(r.citations.get(0).contains("https://example.com"));
        assertEquals("Summary ready.", r.text);
    }

    @Test
    public void modelsAndSpecialists_workProperly() {
        Models.GoalItem goal = new Models.GoalItem(1, "Read", "Learning", 3, 6, "chapters");
        assertEquals(50, goal.getPercent());

        Models.AgentTask task = new Models.AgentTask(
                1, "Trip", "Plan", "Pending", "High", "Today",
                "1. Search flights||2. Compare hotels", 50, "", 100L);
        assertEquals(2, task.getStepLines().size());

        assertTrue(SpecialistRouter.byId("research").preferWebSearch);
        assertEquals("general", SpecialistRouter.byId("unknown").id);
        assertEquals("abc••••xyz", SecureKeyStore.maskToken("abc123456xyz"));
    }
}
