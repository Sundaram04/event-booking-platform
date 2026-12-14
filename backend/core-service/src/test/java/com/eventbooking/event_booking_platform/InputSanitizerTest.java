package com.eventbooking.event_booking_platform;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.eventbooking.event_booking_platform.security.InputSanitizer;

class InputSanitizerTest {

	@Test
	void sanitize_shouldRemoveScriptElementAndItsContent() {
		String result = InputSanitizer.sanitize("Rock Night<script>alert('xss')</script>");

		assertThat(result).isEqualTo("Rock Night");
	}

	@Test
	void sanitize_shouldRemoveEventHandlerAttributesAndTags() {
		String result = InputSanitizer.sanitize("<img src=x onerror=alert(1)>Fun <b onclick=\"x()\">Fest</b>");

		assertThat(result).isEqualTo("Fun Fest");
		assertThat(result).doesNotContain("<", "onerror", "onclick");
	}

	@Test
	void sanitize_shouldRemoveJavascriptUrlAnchors() {
		String result = InputSanitizer.sanitize("<a href=\"javascript:alert(1)\">Click</a>");

		assertThat(result).isEqualTo("Click");
	}

	@Test
	void sanitize_shouldNotLeaveTagsFromEntityEncodedPayload() {
		String result = InputSanitizer.sanitize("&lt;script&gt;alert(1)&lt;/script&gt;");

		assertThat(result).doesNotContain("<script", "</script");
	}

	@Test
	void sanitize_shouldKeepOrdinaryTextUnchanged() {
		String text = "Q&A with Dr. O'Brien: Rock+Roll, 50% off (a=b) @ Hall #3 - \"Live\" ₹1499";

		assertThat(InputSanitizer.sanitize(text)).isEqualTo(text);
	}

	@Test
	void sanitize_shouldPassNullThrough() {
		assertThat(InputSanitizer.sanitize(null)).isNull();
	}
}
