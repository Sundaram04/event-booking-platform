package com.eventbooking.event_booking_platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.eventbooking.event_booking_platform.config.SecurityConfig;
import com.eventbooking.event_booking_platform.controller.AuthController;
import com.eventbooking.event_booking_platform.model.Role;
import com.eventbooking.event_booking_platform.model.User;
import com.eventbooking.event_booking_platform.repository.UserRepository;
import com.eventbooking.event_booking_platform.security.JwtService;
import com.eventbooking.event_booking_platform.service.AuthService;

/**
 * Public registration through the real security chain, controller and AuthService
 * (real JwtService and password encoder); only UserRepository is mocked.
 */
@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, AuthService.class, JwtService.class })
@TestPropertySource(properties = { "jwt.secret=test-secret-test-secret-test-secret-1234567890",
		"jwt.expiration-ms=3600000" })
class AuthRegistrationRoleTest {

	@TestConfiguration
	static class MockMvcSecurityConfig {

		@Bean
		MockMvcBuilderCustomizer securityMockMvcCustomizer() {
			return builder -> builder.apply(springSecurity());
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private UserRepository userRepository;

	private String registerJson(String roleFragment) {
		return "{\"name\":\"Eve\",\"email\":\"eve@test.com\",\"password\":\"Passw0rd!\"" + roleFragment + "}";
	}

	private void mockSavedUser() {
		when(userRepository.save(any(User.class))).thenAnswer(call -> {
			User user = call.getArgument(0);
			user.setId(42L);
			return user;
		});
	}

	private User captureSavedUser() {
		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(captor.capture());
		return captor.getValue();
	}

	@Test
	void register_withoutRole_shouldPersistUserRole() throws Exception {
		mockSavedUser();
		mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerJson("")))
				.andExpect(status().isCreated());

		assertThat(captureSavedUser().getRole()).isEqualTo(Role.USER);
	}

	@Test
	void register_withExplicitUserRole_shouldPersistUserRole() throws Exception {
		mockSavedUser();
		mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerJson(",\"role\":\"USER\""))).andExpect(status().isCreated());

		assertThat(captureSavedUser().getRole()).isEqualTo(Role.USER);
	}

	@Test
	void register_withAdminRole_shouldBeRejectedAndNothingSaved() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerJson(",\"role\":\"ADMIN\"")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		verify(userRepository, never()).save(any());
	}

	@Test
	void register_withOrganizerRole_shouldBeRejectedAndNothingSaved() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerJson(",\"role\":\"ORGANIZER\""))).andExpect(status().isBadRequest());

		verify(userRepository, never()).save(any());
	}

	@Test
	void registerThenLogin_shouldIssueJwtWithPersistedUserRole() throws Exception {
		mockSavedUser();
		mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerJson("")))
				.andExpect(status().isCreated());
		User persisted = captureSavedUser();
		persisted.setId(42L);
		when(userRepository.findByEmailIgnoreCase("eve@test.com")).thenReturn(Optional.of(persisted));

		MvcResult result = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"eve@test.com\",\"password\":\"Passw0rd!\"}")).andExpect(status().isOk())
				.andReturn();

		String token = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");
		assertThat(jwtService.extractRole(token)).isEqualTo("USER");
	}

	@Test
	void login_forSeededAdmin_shouldStillIssueAdminJwtFromPersistedRecord() throws Exception {
		User admin = new User(1L, "Admin", "admin@test.com", passwordEncoder.encode("Passw0rd!"), Role.ADMIN);
		when(userRepository.findByEmailIgnoreCase("admin@test.com")).thenReturn(Optional.of(admin));

		MvcResult result = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin@test.com\",\"password\":\"Passw0rd!\"}")).andExpect(status().isOk())
				.andReturn();

		String token = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");
		assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN");
	}
}
