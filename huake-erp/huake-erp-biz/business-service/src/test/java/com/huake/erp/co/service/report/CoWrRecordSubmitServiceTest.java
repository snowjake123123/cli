package com.huake.erp.co.service.report;

import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrRecordVersionMapper;
import com.huake.erp.co.dao.report.CoWrRuleCcMapper;
import com.huake.erp.co.dao.report.CoWrRuleChainMapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRecordVersion;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.entity.report.CoWrRuleChain;
import com.huake.erp.co.enums.report.IdentityEnum;
import com.huake.erp.co.enums.report.RecordStatusEnum;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.service.report.engine.ChainResolver;
import com.huake.erp.co.service.report.engine.RuleMatchEngine;
import com.huake.erp.co.vo.resp.report.CoWrRecipientRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 草稿收件人预览测试
 *
 * @author 苗朝府
 * @since 2026-11-26
 */
@ExtendWith(MockitoExtension.class)
class CoWrRecordSubmitServiceTest {

    @Mock
    private CoWrRecordVersionMapper coWrRecordVersionMapper;
    @Mock
    private CoWrRecordMapper coWrRecordMapper;
    @Mock
    private CoWrRuleMapper coWrRuleMapper;
    @Mock
    private CoWrRuleChainMapper coWrRuleChainMapper;
    @Mock
    private CoWrRuleCcMapper coWrRuleCcMapper;
    @Mock
    private RuleMatchEngine ruleMatchEngine;
    @Mock
    private ChainResolver chainResolver;

    @InjectMocks
    private CoWrRecordSubmitService submitService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(submitService, "baseMapper", coWrRecordMapper);
    }

    @Test
    void draftAnnualRecordPreviewsReviewerFromMatchedRule() {
        CoWrRecordVersion version = new CoWrRecordVersion();
        version.setVersionId(11L);
        version.setVersionNo(0);
        version.setRecordId(12L);
        CoWrRecord record = new CoWrRecord();
        record.setRecordId(12L);
        record.setReporterId(13L);
        record.setOrgId(14L);
        record.setReportType(ReportTypeEnum.ANNUAL.getCode());
        CoWrRule rule = new CoWrRule();
        rule.setRuleId(15L);
        CoWrRuleChain chain = new CoWrRuleChain();
        chain.setReviewFlag(true);
        chain.setSeq(1);
        CoWrRuleMemberRespVo reviewer = new CoWrRuleMemberRespVo();
        reviewer.setUserId(16L);
        reviewer.setUserName("责任审阅人");

        when(coWrRecordVersionMapper.selectById(11L)).thenReturn(version);
        when(coWrRecordMapper.selectById(12L)).thenReturn(record);
        when(ruleMatchEngine.match(13L, ReportTypeEnum.ANNUAL.getCode())).thenReturn(rule);
        when(coWrRuleChainMapper.selectByRuleId(15L)).thenReturn(List.of(chain));
        when(coWrRuleCcMapper.selectByRuleId(15L)).thenReturn(List.of());
        when(chainResolver.resolveNode(chain, 13L, 14L)).thenReturn(List.of(reviewer));

        List<CoWrRecipientRespVo> result = submitService.previewDraftRecipients(11L);

        assertEquals(1, result.size());
        assertEquals(16L, result.get(0).getUserId());
        assertEquals("责任审阅人", result.get(0).getUserName());
        assertEquals(IdentityEnum.REVIEWER.getCode(), result.get(0).getIdentity());
        assertEquals(Boolean.FALSE, result.get(0).getReviewFlag());
    }

    @Test
    void withdrawnDraftUsesLatestRuleButReturnedKeepsSnapshot() {
        CoWrRecord record = new CoWrRecord();
        record.setStatus(RecordStatusEnum.DRAFT.getCode());
        assertTrue(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(submitService, "useLatestRule", record, false)));

        record.setStatus(RecordStatusEnum.RETURNED.getCode());
        assertFalse(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(submitService, "useLatestRule", record, false)));
    }

    @Test
    void submittedVersionDoesNotPreviewCurrentRule() {
        CoWrRecordVersion version = new CoWrRecordVersion();
        version.setVersionId(11L);
        version.setVersionNo(1);
        when(coWrRecordVersionMapper.selectById(11L)).thenReturn(version);

        List<CoWrRecipientRespVo> result = submitService.previewDraftRecipients(11L);

        assertTrue(result.isEmpty());
        verify(coWrRecordVersionMapper).selectById(11L);
        verifyNoInteractions(ruleMatchEngine, chainResolver);
    }
}
