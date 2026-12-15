package com.huake.erp.mail.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.dao.MailSingleShowDetailMapper;
import com.huake.erp.mail.dao.MailSingleShowDispatchLaneMapper;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.service.MailSingleShowDispatchStateService.DispatchClaim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MailSingleShowDispatchStateServiceTest {

    private final MailSingleShowDetailMapper detailMapper = mock(MailSingleShowDetailMapper.class);
    private final MailSingleShowDispatchLaneMapper laneMapper = mock(MailSingleShowDispatchLaneMapper.class);
    private MailSingleShowDispatchStateService service;
    private DispatchClaim claim;

    @BeforeEach
    void setUp() {
        service = new MailSingleShowDispatchStateService();
        ReflectionTestUtils.setField(service, "detailMapper", detailMapper);
        ReflectionTestUtils.setField(service, "laneMapper", laneMapper);

        MailSingleShowTask task = new MailSingleShowTask();
        task.setSenderFingerprint("sender-key");
        MailSingleShowDetail detail = new MailSingleShowDetail();
        detail.setId(10L);
        detail.setFenceVersion(3L);
        claim = new DispatchClaim(task, detail, "lease-token", 4L);
    }

    @Test
    void renewsLaneAndDetailUnderSameClaim() {
        when(laneMapper.renew("sender-key", "lease-token", 4L, 2100)).thenReturn(1);
        when(detailMapper.renewLease(10L, "lease-token", 3L, 2100)).thenReturn(1);

        assertDoesNotThrow(() -> service.renewLease(claim, 2100));

        verify(laneMapper).renew("sender-key", "lease-token", 4L, 2100);
        verify(detailMapper).renewLease(10L, "lease-token", 3L, 2100);
    }

    @Test
    void failsClosedWhenEitherLeaseCannotBeRenewed() {
        when(laneMapper.renew("sender-key", "lease-token", 4L, 2100)).thenReturn(1);
        when(detailMapper.renewLease(10L, "lease-token", 3L, 2100)).thenReturn(0);

        assertThrows(ServiceException.class, () -> service.renewLease(claim, 2100));
    }
}
