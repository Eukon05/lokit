package ovh.eukon05.lokit.identityservice.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ovh.eukon05.lokit.identityservice.service.IdentityService;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class IdpSyncScheduler {
    private final IdentityService service;

    @Scheduled(initialDelay = 0, fixedRate = 1, timeUnit = TimeUnit.HOURS)
    public void idpSync() {
        service.idpSync();
        log.debug("Next IdP synchronization scheduled for: {}", Instant.now().plus(1, ChronoUnit.HOURS));
    }
}
