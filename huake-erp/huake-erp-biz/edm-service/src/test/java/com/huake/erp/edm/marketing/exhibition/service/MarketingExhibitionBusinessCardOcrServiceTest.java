package com.huake.erp.edm.marketing.exhibition.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.ocr.JhAiBusinessCardOcrClient;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRawResult;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRequest;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionPlanMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlan;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitCardOcrReqVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 名片识别鉴权和上传文件的租户组织归属。 */
class MarketingExhibitionBusinessCardOcrServiceTest {
    private final MarketingExhibitionBusinessCardOcrService service = new MarketingExhibitionBusinessCardOcrService();
    private final MarketingExhibitionPlanMapper plans = mock(MarketingExhibitionPlanMapper.class);
    private final SysFileService files = mock(SysFileService.class);
    private final SysFileRelatedService relations = mock(SysFileRelatedService.class);
    private final JhAiBusinessCardOcrClient client = mock(JhAiBusinessCardOcrClient.class);
    private final MarketingExhibitionVisitCardOcrReqVo req = new MarketingExhibitionVisitCardOcrReqVo();
    private final SecurityUserInfo user = SecurityUserInfo.build(11L, 22L, 33L);
    private final SysFile file = mock(SysFile.class);

    @BeforeEach
    void setup() {
        SecurityUtil.setUser(user);
        ReflectionTestUtils.setField(service, "planMapper", plans);
        ReflectionTestUtils.setField(service, "sysFileService", files);
        ReflectionTestUtils.setField(service, "sysFileRelatedService", relations);
        ReflectionTestUtils.setField(service, "ocrClient", client);
        req.setPlanId(1L);
        req.setCardFileId(2L);
        when(plans.selectOne(any())).thenReturn(new MarketingExhibitionPlan());
        when(files.getFileByFileId(2L)).thenReturn(file);
        when(file.getFileExt()).thenReturn("BMP");
        when(file.getFileBytes()).thenReturn(512L);
        when(file.getFileSourceType()).thenReturn("OSS");
        when(file.getFilePath()).thenReturn("https://oss.example/11/22/card.bmp");
        when(client.recognize(any(), any())).thenReturn(new BusinessCardOcrRawResult());
    }

    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    @Test
    void adminAndMissingOrgCannotReadFiles() {
        user.setIsTenantAdmin(true);
        assertThrows(ServiceException.class, () -> service.recognize(req));
        user.setIsTenantAdmin(false);
        user.setOrgId(null);
        assertThrows(ServiceException.class, () -> service.recognize(req));
        verifyNoInteractions(plans, files, client);
    }

    @Test
    void rejectsForeignAndAmbiguousPaths() {
        for (String key : new String[]{"11/221/card.bmp", "12/22/card.bmp", "11/22/../21/card.bmp", "//host/11/22/card.bmp"}) {
            when(file.getFileStoragePath()).thenReturn(key);
            assertThrows(ServiceException.class, () -> service.recognize(req));
        }
        verifyNoInteractions(client);
    }

    @Test
    void bmpInCurrentDirectoryHasStableRequestId() {
        String key = "11/22/card.bmp";
        when(file.getFileStoragePath()).thenReturn(key);
        service.recognize(req);
        var sent = ArgumentCaptor.forClass(BusinessCardOcrRequest.class);
        verify(client).recognize(sent.capture(), eq(user));
        assertEquals("image/bmp", sent.getValue().getMimeType());
        assertEquals(MarketingExhibitionBusinessCardOcrService.requestId(user, key, "zh"), sent.getValue().getRequestId());
        assertNotEquals(sent.getValue().getRequestId(), MarketingExhibitionBusinessCardOcrService.requestId(user, key, "en"));
    }
}
