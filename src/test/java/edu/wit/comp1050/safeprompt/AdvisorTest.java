package edu.wit.comp1050.safeprompt;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class AdvisorTest {

    private Advisor advisor = new Advisor();

    @Test
    void countDigitsIgnoresDashes() {
        assertEquals(10, advisor.countDigits("617-555-0123"));
        assertEquals(0, advisor.countDigits("hello"));
    }

    @Test
    void cleanWordRemovesEndPunctuation() {
        assertEquals("andrew@wit.edu", advisor.cleanWord("andrew@wit.edu,"));
    }

    @Test
    void findsEachType() {
        ArrayList<Detection> list = advisor.scan("SSN 123-45-6789 call 617-555-0123 card 4111111111111111 email a@b.com");
        assertEquals(4, list.size());
        assertEquals("SSN", list.get(0).getType());
        assertEquals("PHONE", list.get(1).getType());
        assertEquals("CARD", list.get(2).getType());
        assertEquals("EMAIL", list.get(3).getType());
    }

    @Test
    void digitCountBoundaries() {
        assertTrue(advisor.scan("code 12345678").isEmpty());          // 8 digits: nothing
        assertEquals("SSN", advisor.scan("id 123456789").get(0).getType());
        assertTrue(advisor.scan("id 123456789012").isEmpty());        // 12 digits: nothing
        assertTrue(advisor.scan("id 12345678901234567").isEmpty());   // 17 digits: nothing
    }

    @Test
    void emptyPromptFindsNothing() {
        assertTrue(advisor.scan("").isEmpty());
    }

    @Test
    void phoneWithASpaceIsFound() {
        String text = "call (617) 555-0123 today";
        ArrayList<Detection> list = advisor.scan(text);
        assertEquals(1, list.size());
        assertEquals("PHONE", list.get(0).getType());
        assertEquals("(617) 555-0123", list.get(0).getText());
        assertEquals("call [PHONE] today", advisor.redact(text, list));
    }

    @Test
    void phoneWithTwoSpacesIsFound() {
        String text = "my cell is 617 555 0123.";
        ArrayList<Detection> list = advisor.scan(text);
        assertEquals(1, list.size());
        assertEquals("617 555 0123", list.get(0).getText());
        assertEquals("my cell is [PHONE].", advisor.redact(text, list));
    }

    @Test
    void smallNumbersAreNotAPhone() {
        assertTrue(advisor.scan("my scores were 85 90 77 88").isEmpty());
        assertTrue(advisor.scan("room 101 is on floor 3").isEmpty());
    }

    @Test
    void apiKeyIsFoundAsHighRisk() {
        String text = "my key is sk-proj-4f9a8b7c6d5e4f3a2b1c, keep it secret";
        ArrayList<Detection> list = advisor.scan(text);
        assertEquals(1, list.size());
        assertEquals("API_KEY", list.get(0).getType());
        assertEquals("HIGH", list.get(0).getRisk());
        assertEquals("my key is [API_KEY], keep it secret", advisor.redact(text, list));
    }

    @Test
    void longMixedWordIsAnApiKey() {
        assertTrue(advisor.isApiKey("a8F3kL92mQx7Zt4Wp1Rb"));     // 20 characters, letters and digits
        assertFalse(advisor.isApiKey("a8F3kL92mQx7Zt4Wp1R"));     // 19 characters: too short
        assertFalse(advisor.isApiKey("internationalization"));   // letters only
        assertFalse(advisor.isApiKey("https://example.com/page123abc"));   // a link
    }

    @Test
    void redactSkipsUncheckedItems() {
        String text = "email a@b.com call 617-555-0123";
        ArrayList<Detection> list = advisor.scan(text);
        assertEquals("email [EMAIL] call [PHONE]", advisor.redact(text, list));
        list.get(1).setAccepted(false);
        assertEquals("email [EMAIL] call 617-555-0123", advisor.redact(text, list));
    }

    @Test
    void verdictFollowsHighestCheckedRisk() {
        ArrayList<Detection> list = advisor.scan("SSN 123-45-6789 email a@b.com");
        assertEquals("Do not send", advisor.getVerdict(list));
        list.get(0).setAccepted(false);
        assertEquals("Review suggested", advisor.getVerdict(list));
        list.get(1).setAccepted(false);
        assertEquals("Safe to send", advisor.getVerdict(list));
    }

    @Test
    void customWordIsHighRisk() {
        advisor.addCustomWord("Buck Mason");
        Detection d = advisor.scan("I work at Buck Mason").get(0);
        assertEquals("CUSTOM", d.getType());
        assertEquals("HIGH", d.getRisk());
    }

    @Test
    void blankAndDuplicateWordsAreRejected() {
        assertTrue(advisor.addCustomWord("Fenway"));
        assertFalse(advisor.addCustomWord("Fenway"));
        assertFalse(advisor.addCustomWord("   "));
    }

    @Test
    void saveThenLoadCustomWords(@TempDir Path folder) {
        String file = folder.resolve("words.txt").toString();
        advisor.addCustomWord("Buck Mason");
        assertTrue(advisor.saveCustomWords(file));

        Advisor other = new Advisor();
        other.loadCustomWords(file);
        assertEquals(1, other.getCustomWords().size());
        assertEquals("Buck Mason", other.getCustomWords().get(0));
    }

    @Test
    void missingFileDoesNotCrash(@TempDir Path folder) {
        advisor.loadCustomWords(folder.resolve("missing.txt").toString());
        assertTrue(advisor.getCustomWords().isEmpty());
    }
}
