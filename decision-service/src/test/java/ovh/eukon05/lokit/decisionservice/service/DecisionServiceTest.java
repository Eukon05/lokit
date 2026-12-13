package ovh.eukon05.lokit.decisionservice.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import ovh.eukon05.lokit.decisionservice.cache.DecisionCache;
import ovh.eukon05.lokit.decisionservice.exception.DeviceWithoutRoomException;
import ovh.eukon05.lokit.decisionservice.model.DecisionStatus;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(DecisionServiceTest.class)
@Configuration(proxyBeanMethods = false)
@ComponentScan(basePackageClasses = DecisionService.class)
class DecisionServiceTest {
    private static final String CARD_ID = "12345678";
    private static final UUID DEVICE_ID = UUID.randomUUID();
    private static final UUID ROOM_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();

    @MockitoBean
    private DecisionCache cache;

    @Autowired
    private DecisionService decisionService;

    @Test
    void deniesInactiveCard() {
        when(cache.isCardActive(CARD_ID)).thenReturn(false);

        assertEquals(DecisionStatus.CARD_DISABLED, decisionService.getDecision(CARD_ID, DEVICE_ID));
    }

    @Test
    void deniesDeviceWithoutRoom() {
        when(cache.isCardActive(CARD_ID)).thenReturn(true);
        when(cache.getDeviceRoomMapping(DEVICE_ID)).thenThrow(new DeviceWithoutRoomException(DEVICE_ID));

        assertEquals(DecisionStatus.DEVICE_NOT_ASSIGNED, decisionService.getDecision(CARD_ID, DEVICE_ID));
    }

    @Test
    void deniesInactiveRoom() {
        when(cache.isCardActive(CARD_ID)).thenReturn(true);
        when(cache.getDeviceRoomMapping(DEVICE_ID)).thenReturn(ROOM_ID);
        when(cache.isRoomActive(ROOM_ID)).thenReturn(false);

        assertEquals(DecisionStatus.ROOM_DISABLED, decisionService.getDecision(CARD_ID, DEVICE_ID));
    }

    @Test
    void allowsEntryWhenAtLeastOneRoleIsPermitted() {
        givenActiveCardAndRoom();
        when(cache.isEntryPermitted(USER_ID, ROOM_ID)).thenReturn(true);

        assertEquals(DecisionStatus.OK, decisionService.getDecision(CARD_ID, DEVICE_ID));
    }

    @Test
    void deniesEntryWhenNoRoleIsPermitted() {
        givenActiveCardAndRoom();
        when(cache.isEntryPermitted(USER_ID, ROOM_ID)).thenReturn(false);

        assertEquals(DecisionStatus.INSUFFICIENT_ROLE, decisionService.getDecision(CARD_ID, DEVICE_ID));
    }

    private void givenActiveCardAndRoom() {
        when(cache.isCardActive(CARD_ID)).thenReturn(true);
        when(cache.getDeviceRoomMapping(DEVICE_ID)).thenReturn(ROOM_ID);
        when(cache.isRoomActive(ROOM_ID)).thenReturn(true);
        when(cache.getCardUserMapping(CARD_ID)).thenReturn(USER_ID);
    }
}
