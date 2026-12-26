package ovh.eukon05.lokit.decisionservice.cache;

import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;
import ovh.eukon05.lokit.common.config.RabbitConstants;
import ovh.eukon05.lokit.common.event.dto.*;
import ovh.eukon05.lokit.common.proto.CardServiceGrpc;
import ovh.eukon05.lokit.common.proto.DeviceServiceGrpc;
import ovh.eukon05.lokit.common.proto.RoleServiceGrpc;
import ovh.eukon05.lokit.common.proto.RoomServiceGrpc;
import ovh.eukon05.lokit.decisionservice.client.CardServiceClient;
import ovh.eukon05.lokit.decisionservice.client.DeviceServiceClient;
import ovh.eukon05.lokit.decisionservice.client.RoleServiceClient;
import ovh.eukon05.lokit.decisionservice.client.RoomServiceClient;
import ovh.eukon05.lokit.decisionservice.filter.DeviceTokenFilter;
import ovh.eukon05.lokit.decisionservice.listener.CacheWarmupListener;
import ovh.eukon05.lokit.decisionservice.model.*;
import ovh.eukon05.lokit.decisionservice.service.DecisionService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "server.port=0",
        "spring.data.redis.ssl.enabled=false",
        "spring.rabbitmq.ssl.enabled=false",
        "spring.rabbitmq.ssl.bundle="
})
@AutoConfigureMockMvc
class DecisionCacheIntegrationTest {
    private static final String CARD_ID = "12345678";
    private static final String DEVICE_TOKEN = "test-device-token";
    private static final UUID DEVICE_ID = UUID.fromString("132b9284-c4bd-4af7-bf8e-929b8373268e");
    private static final UUID ROOM_ID = UUID.fromString("e1466006-6b4d-45a1-909c-90826a57dd50");
    private static final UUID USER_ID = UUID.fromString("b84396e3-c2ca-4127-aa82-07e6db9164b2");
    private static final UUID ROLE_ID = UUID.fromString("cfb0fc4e-c86b-4c0f-a39b-e3ad36eef53c");

    @Container
    private static final RedisContainer redis = new RedisContainer(DockerImageName.parse("redis:7.4-alpine"));
    @Container
    private static final RabbitMQContainer rabbitMq = new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-alpine"));

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private DecisionService decisionService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeviceTokenFilter deviceTokenFilter;

    @Autowired
    private CacheWarmupListener cacheWarmupListener;

    @MockitoBean
    private CardServiceClient cardClient;

    @MockitoBean
    private DeviceServiceClient deviceClient;

    @MockitoBean
    private RoleServiceClient roleClient;

    @MockitoBean
    private RoomServiceClient roomClient;

    // Required to start the Spring context correctly
    @MockitoBean
    private CardServiceGrpc.CardServiceBlockingStub cardServiceStub;
    @MockitoBean
    private DeviceServiceGrpc.DeviceServiceBlockingStub deviceServiceStub;
    @MockitoBean
    private RoleServiceGrpc.RoleServiceBlockingStub roleServiceStub;
    @MockitoBean
    private RoomServiceGrpc.RoomServiceBlockingStub roomServiceStub;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);

        registry.add("spring.rabbitmq.host", rabbitMq::getHost);
        registry.add("spring.rabbitmq.port", rabbitMq::getAmqpPort);
        registry.add("spring.rabbitmq.username", rabbitMq::getAdminUsername);
        registry.add("spring.rabbitmq.password", rabbitMq::getAdminPassword);
    }

    @BeforeEach
    void clearRedis() {
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void roleDisablePropagatesToCache() {
        givenAllowedAccess();

        rabbitTemplate.convertAndSend(
                RabbitConstants.EXCHANGE_NAME,
                RabbitConstants.ROLE_DISABLED_ROUTING_KEY,
                new RoleDisabledEventDTO(Instant.now(), ROLE_ID)
        );

        await().atMost(Duration.ofSeconds(2))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> assertEquals(DecisionStatus.INSUFFICIENT_ROLE, decisionService.getDecision(CARD_ID, DEVICE_ID)));
    }

    @Test
    void revokedDeviceTokenIsRejected() throws Exception {
        String tokenHash = sha256(DEVICE_TOKEN);

        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME,
                RabbitConstants.DEVICE_TOKEN_ASSIGNED_ROUTING_KEY,
                new DeviceTokenAssignedEventDTO(Instant.now(), DEVICE_ID, tokenHash));
        awaitTokenMapping(tokenHash);

        MockHttpServletResponse acceptedResponse = new MockHttpServletResponse();
        MockFilterChain acceptedChain = new MockFilterChain();
        deviceTokenFilter.doFilter(requestWithToken(DEVICE_TOKEN), acceptedResponse, acceptedChain);

        assertEquals(HttpStatus.OK.value(), acceptedResponse.getStatus());
        assertNotNull(acceptedChain.getRequest());
        assertEquals(DEVICE_ID, SecurityContextHolder.getContext().getAuthentication().getPrincipal());

        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME,
                RabbitConstants.DEVICE_TOKEN_REVOKED_ROUTING_KEY,
                new DeviceTokenRevokedEventDTO(Instant.now(), DEVICE_ID));

        await().atMost(Duration.ofSeconds(2))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> assertNotEquals(true, redisTemplate.hasKey(
                        RedisCacheKeys.REDIS_TOKEN_HASH_DEVICE_MAPPING_KEY.formatted(tokenHash))));
        SecurityContextHolder.clearContext();

        MockHttpServletResponse rejectedResponse = new MockHttpServletResponse();
        MockFilterChain rejectedChain = new MockFilterChain();
        deviceTokenFilter.doFilter(requestWithToken(DEVICE_TOKEN), rejectedResponse, rejectedChain);

        assertEquals(HttpStatus.UNAUTHORIZED.value(), rejectedResponse.getStatus());
        assertNull(rejectedChain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void decisionEndpointHandlesRequests() throws Exception {
        givenAllowedAccess();
        String tokenHash = sha256(DEVICE_TOKEN);

        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME,
                RabbitConstants.DEVICE_TOKEN_ASSIGNED_ROUTING_KEY,
                new DeviceTokenAssignedEventDTO(Instant.now(), DEVICE_ID, tokenHash));
        awaitTokenMapping(tokenHash);

        mockMvc.perform(post("/api/v1/decision")
                        .header(AUTHORIZATION, "Bearer " + DEVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardId": "%s"}
                                """.formatted(CARD_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.decision").value(true));

        mockMvc.perform(post("/api/v1/decision")
                        .header(AUTHORIZATION, "Bearer " + DEVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardId": "INVALID"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/decision")
                        .header(AUTHORIZATION, "Bearer unknown-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardId": "%s"}
                                """.formatted(CARD_ID)))
                .andExpect(status().isUnauthorized());

        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME,
                RabbitConstants.ROOM_ROLE_REMOVED,
                new RoomRoleRemovedEventDTO(Instant.now(), ROOM_ID, ROLE_ID));

        await().atMost(Duration.ofSeconds(2))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> assertEquals(DecisionStatus.INSUFFICIENT_ROLE, decisionService.getDecision(CARD_ID, DEVICE_ID)));

        mockMvc.perform(post("/api/v1/decision")
                        .header(AUTHORIZATION, "Bearer " + DEVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardId": "%s"}
                                """.formatted(CARD_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INSUFFICIENT_ROLE"))
                .andExpect(jsonPath("$.decision").value(false));
    }

    @Test
    void cacheWarmupPopulatesRedis() throws Exception {
        when(cardClient.listActiveCards()).thenReturn(List.of(new CardState(CARD_ID, USER_ID)));
        when(roleClient.listActiveRoles()).thenReturn(List.of(ROLE_ID));
        when(roleClient.listUserRoles()).thenReturn(List.of(new UserState(USER_ID, Set.of(ROLE_ID))));
        when(roomClient.listActiveRooms()).thenReturn(List.of(new RoomState(ROOM_ID, Set.of(ROLE_ID))));
        when(deviceClient.listActiveDevices())
                .thenReturn(List.of(new DeviceState(DEVICE_ID, ROOM_ID, DEVICE_TOKEN)));

        cacheWarmupListener.populateCache();
        assertEquals(DecisionStatus.OK, decisionService.getDecision(CARD_ID, DEVICE_ID));
    }

    private void givenAllowedAccess() {
        Instant timestamp = Instant.now();
        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME, RabbitConstants.ROLE_CREATED_ROUTING_KEY,
                new RoleCreatedEventDTO(timestamp, ROLE_ID));
        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME, RabbitConstants.ROOM_CREATED_ROUTING_KEY,
                new RoomCreatedEventDTO(timestamp, ROOM_ID));
        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME, RabbitConstants.CARD_CREATED_ROUTING_KEY,
                new CardCreatedEventDTO(timestamp, CARD_ID, USER_ID));
        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME, RabbitConstants.DEVICE_ROOM_ASSIGNED_ROUTING_KEY,
                new DeviceRoomAssignedEventDTO(timestamp, DEVICE_ID, ROOM_ID));
        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME, RabbitConstants.ROOM_ROLE_ASSIGNED,
                new RoomRoleAddedEventDTO(timestamp, ROOM_ID, ROLE_ID));
        rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_NAME, RabbitConstants.USER_ROLE_ASSIGNED_ROUTING_KEY,
                new UserRoleAddedEventDTO(timestamp, USER_ID, ROLE_ID));

        await().atMost(Duration.ofSeconds(2))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> assertEquals(DecisionStatus.OK, decisionService.getDecision(CARD_ID, DEVICE_ID)));
    }

    private void awaitTokenMapping(String tokenHash) {
        String key = RedisCacheKeys.REDIS_TOKEN_HASH_DEVICE_MAPPING_KEY.formatted(tokenHash);

        await().atMost(Duration.ofSeconds(2))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> assertEquals(
                        DEVICE_ID.toString(),
                        redisTemplate.opsForValue().get(key)
                ));
    }

    private static MockHttpServletRequest requestWithToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AUTHORIZATION, "Bearer " + token);
        return request;
    }

    private static String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}