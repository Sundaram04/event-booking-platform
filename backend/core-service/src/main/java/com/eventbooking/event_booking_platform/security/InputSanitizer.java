package com.eventbooking.event_booking_platform.security;

import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.web.util.HtmlUtils;

/**
 * Plain-text policy for user-supplied event text. Event titles, descriptions and
 * locations do not need HTML, so every tag is removed (the content of script and
 * style elements is dropped as well) using the OWASP Java HTML Sanitizer.
 *
 * This is INPUT sanitization. The returned string is plain text, not HTML-encoded:
 * clients must still render it as text (React does this by default).
 */
public final class InputSanitizer {

	// No elements and no attributes are allowed
	private static final PolicyFactory PLAIN_TEXT = new HtmlPolicyBuilder().toFactory();

	private static final int MAX_PASSES = 100;

	private InputSanitizer() {
	}

	public static String sanitize(String input) {
		if (input == null) {
			return null;
		}
		// The sanitizer entity-encodes its output; decode it back so that ordinary text
		// such as "Q&A" or "Rock+Roll" is stored unchanged.
		String cleaned = HtmlUtils.htmlUnescape(PLAIN_TEXT.sanitize(input));

		// Entity-encoded or nested input such as "&lt;script&gt;" decodes to a literal tag;
		// run it through the policy again until the value stops changing (a fixed point), so
		// no tag survives. A pass never makes the value longer, so this terminates; the cap is
		// only a CPU guard and the input is rejected (fail closed) if it is ever reached.
		boolean stable = false;
		for (int i = 0; i < MAX_PASSES; i++) {
			if (cleaned.indexOf('<') < 0) {
				stable = true;
				break;
			}
			String next = HtmlUtils.htmlUnescape(PLAIN_TEXT.sanitize(cleaned));
			if (next.equals(cleaned)) {
				stable = true;
				break;
			}
			cleaned = next;
		}
		if (!stable) {
			throw new IllegalArgumentException("Text contains too much nested markup");
		}
		return cleaned.trim();
	}
}
