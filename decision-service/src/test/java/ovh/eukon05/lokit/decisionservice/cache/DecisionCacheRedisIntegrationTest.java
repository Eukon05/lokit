package ovh.eukon05.lokit.decisionservice.cache;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.filter.OncePerRequestFilter;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import ovh.eukon05.lokit.common.event.dto.*;
import ovh.eukon05.lokit.decisionservice.listener.CacheWarmupListener;
import ovh.eukon05.lokit.decisionservice.listener.EventListener;
import ovh.eukon05.lokit.decisionservice.model.DecisionStatus;
import ovh.eukon05.lokit.decisionservice.service.DecisionService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;

@Testcontainers(disabledWithoutDocker = true)
@SpringJUnitConfig(DecisionCacheRedisIntegrationTest.TestConfiguration.class)
class DecisionCacheRedisIntegrationTest {
    private static final String CARD_ID = "12345678";
    private static final String DEVICE_TOKEN = "test-device-token";
    private static final UUID DEVICE_ID = UUID.fromString("132b9284-c4bd-4af7-bf8e-929b8373268e");
    private static final UUID ROOM_ID = UUID.fromString("e1466006-6b4d-45a1-909c-90826a57dd50");
    private static final UUID USER_ID = UUID.fromString("b84396e3-c2ca-4127-aa82-07e6db9164b2");
    private static final UUID ROLE_ID = UUID.fromString("cfb0fc4e-c86b-4c0f-a39b-e3ad36eef53c");

    @Container
    private static final GenericContainer<?> redis =
            new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);

    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private DecisionService decisionService;
    @Autowired
    private OncePerRequestFilter deviceTokenFilter;
    @Autowired
    private EventListener eventListener;

    @DynamicPropertySource
    static void configureRedis(DynamicPropertyRegistry registry) {
        registry.add("lokit.test.redis.host", redis::getHost);
        registry.add("lokit.test.redis.port", () -> redis.getMappedPort(6379));
    }

    @BeforeEach
    void clearRedisDatabase() {
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void decisionStateSurvivesDecisionServiceRestart() {
        givenAllowedAccess();

        assertThat(decisionService.getDecision(CARD_ID, DEVICE_ID)).isEqualTo(DecisionStatus.OK);

        try (AnnotationConfigApplicationContext restartedContext = new AnnotationConfigApplicationContext()) {
            restartedContext.getEnvironment().getPropertySources().addFirst(
                    new org.springframework.core.env.MapPropertySource(
                            "redis-test",
                            Map.of(
                                    "lokit.test.redis.host", redis.getHost(),
                                    "lokit.test.redis.port", redis.getMappedPort(6379)
                            )
                    )
            );
            restartedContext.register(TestConfiguration.class);
            restartedContext.refresh();

            assertThat(restartedContext.getBean(DecisionService.class).getDecision(CARD_ID, DEVICE_ID))
                    .isEqualTo(DecisionStatus.OK);
        }
    }

    @Test
    void roleDisableIsImmediatelyReflectedInDecision() {
        givenAllowedAccess();

        eventListener.receiveRoleDisabledEvent(new RoleDisabledEventDTO(Instant.now(), ROLE_ID));

        assertThat(decisionService.getDecision(CARD_ID, DEVICE_ID)).isEqualTo(DecisionStatus.INSUFFICIENT_ROLE);
    }

    @Test
    void revokedDeviceTokenIsRejectedByAuthenticationFilter() throws Exception {
        String tokenHash = sha256(DEVICE_TOKEN);
        eventListener.receiveDeviceTokenAssignedEvent(
                new DeviceTokenAssignedEventDTO(Instant.now(), DEVICE_ID, tokenHash)
        );

        MockHttpServletResponse acceptedResponse = new MockHttpServletResponse();
        deviceTokenFilter.doFilter(requestWithToken(DEVICE_TOKEN), acceptedResponse, (request, response) -> {
        });
        assertThat(acceptedResponse.getStatus()).isEqualTo(200);
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(DEVICE_ID);

        eventListener.receiveDeviceTokenRevokedEvent(new DeviceTokenRevokedEventDTO(Instant.now(), DEVICE_ID));
        SecurityContextHolder.clearContext();
        MockHttpServletResponse rejectedResponse = new MockHttpServletResponse();
        deviceTokenFilter.doFilter(requestWithToken(DEVICE_TOKEN), rejectedResponse, (request, response) -> {
        });

        assertThat(rejectedResponse.getStatus()).isEqualTo(401);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private void givenAllowedAccess() {
        Instant timestamp = Instant.now();
        eventListener.receiveRoleCreatedEvent(new RoleCreatedEventDTO(timestamp, ROLE_ID));
        eventListener.receiveRoomCreatedEvent(new RoomCreatedEventDTO(timestamp, ROOM_ID));
        eventListener.receiveCardCreatedEvent(new CardCreatedEventDTO(timestamp, CARD_ID, USER_ID));
        eventListener.receiveDeviceRoomAssignedEvent(
                new DeviceRoomAssignedEventDTO(timestamp, DEVICE_ID, ROOM_ID)
        );
        eventListener.receiveRoomRoleAddedEvent(new RoomRoleAddedEventDTO(timestamp, ROOM_ID, ROLE_ID));
        eventListener.receiveUserRoleAddedEvent(new UserRoleAddedEventDTO(timestamp, USER_ID, ROLE_ID));
    }

    private static MockHttpServletRequest requestWithToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AUTHORIZATION, "Bearer " + token);
        return request;
    }

    private static String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return java.util.HexFormat.of().formatHex(digest);
    }

    private static long percentile(List<Long> sortedValues, double percentile) {
        return sortedValues.get((int) Math.ceil(percentile * sortedValues.size()) - 1);
    }

    @Configuration(proxyBeanMethods = false)
    @ComponentScan(
            basePackages = {
                    "ovh.eukon05.lokit.decisionservice.cache",
                    "ovh.eukon05.lokit.decisionservice.service",
                    "ovh.eukon05.lokit.decisionservice.filter",
                    "ovh.eukon05.lokit.decisionservice.listener"
            },
            excludeFilters = {
                    @ComponentScan.Filter(
                            type = FilterType.ANNOTATION,
                            classes = Configuration.class
                    ),
                    @ComponentScan.Filter(
                            type = FilterType.ASSIGNABLE_TYPE,
                            classes = CacheWarmupListener.class
                    )
            }
    )
    static class TestConfiguration {
        @Bean
        LettuceConnectionFactory redisConnectionFactory(
                @Value("${lokit.test.redis.host}") String host,
                @Value("${lokit.test.redis.port}") int port
        ) {
            return new LettuceConnectionFactory(host, port);
        }

        @Bean
        StringRedisTemplate stringRedisTemplate(LettuceConnectionFactory connectionFactory) {
            return new StringRedisTemplate(connectionFactory);
        }

    }
}
