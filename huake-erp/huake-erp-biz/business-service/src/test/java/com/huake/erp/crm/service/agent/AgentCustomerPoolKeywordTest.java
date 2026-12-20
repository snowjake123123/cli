package com.huake.erp.crm.service.agent;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.vo.agent.AgentCustomerListRespVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 公海客户查询关键词下限（GGXM-7458 新增要求）。
 *
 * <p>公海查询必须带至少 2 个字符的明确关键词；无关键词、空白、单字符在第 1 页或第 51 页都必须在
 * 服务端直接拒绝，不能返回列表、总数或下一页提示。CLI 侧另有同口径前置校验。</p>
 *
 * @author 开发工程师
 * @since 2026-12-20
 */
@ExtendWith(MockitoExtension.class)
class AgentCustomerPoolKeywordTest {

    /** 公海查询关键词不足错误码（AgentErrorCode.POOL_KEYWORD_TOO_SHORT）。 */
    private static final int POOL_KEYWORD_TOO_SHORT = 87032;

    /** 服务端统一提示，不拼接关键词真实值。 */
    private static final String POOL_KEYWORD_MESSAGE = "公海查询至少输入 2 个字符关键词";

    @Mock
    private CrmOpenPoolService crmOpenPoolService;

    @InjectMocks
    private AgentCustomerService customerService;

    /**
     * 无 keyword、纯空白、1 个字符（含前后空格）均拒绝，且不触碰公海查询服务。
     */
    @Test
    void rejectsMissingBlankAndSingleCharKeyword() {
        for (String keyword : Arrays.asList(null, "", "   ", "\t\n", "麦", " 麦 ")) {
            AgentPageReqVo reqVo = new AgentPageReqVo();
            reqVo.setKeyword(keyword);
            BaseResult<AgentPageRespVo<AgentCustomerListRespVo>> result = customerService.poolPage(reqVo);
            assertFalse(result.isSuccess(), "keyword=" + keyword + " 应被拒绝");
            assertEquals(POOL_KEYWORD_TOO_SHORT, result.getCode());
            assertEquals(POOL_KEYWORD_MESSAGE, result.getMsg());
            assertNull(result.getData(), "拒绝时不能返回列表或总数");
        }
        verifyNoInteractions(crmOpenPoolService);
    }

    /**
     * 第 51 页不带 keyword 同样拒绝，不能靠翻页绕过。
     */
    @Test
    void rejectsPage51WithoutKeyword() {
        AgentPageReqVo reqVo = new AgentPageReqVo();
        reqVo.setPageNum(51);
        reqVo.setPageSize(2);
        BaseResult<AgentPageRespVo<AgentCustomerListRespVo>> result = customerService.poolPage(reqVo);
        assertFalse(result.isSuccess());
        assertEquals(POOL_KEYWORD_TOO_SHORT, result.getCode());
        assertNull(result.getData());
        verifyNoInteractions(crmOpenPoolService);
    }

    /**
     * 2 个字符关键词允许查询，关键词原样下传。
     */
    @Test
    void allowsTwoCharKeyword() {
        when(crmOpenPoolService.getOpenPoolList(any())).thenReturn(pageOf("AB"));
        AgentPageReqVo reqVo = new AgentPageReqVo();
        reqVo.setKeyword("AB");
        BaseResult<AgentPageRespVo<AgentCustomerListRespVo>> result = customerService.poolPage(reqVo);
        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().getTotal());
        assertEquals("AB", capturedKeyword());
    }

    /**
     * 中文关键词“麦德龙”正常查询；首尾空白不计入字符数，查询前去除。
     */
    @Test
    void allowsChineseKeyword() {
        when(crmOpenPoolService.getOpenPoolList(any())).thenReturn(pageOf("麦德龙"));
        AgentPageReqVo reqVo = new AgentPageReqVo();
        reqVo.setKeyword(" 麦德龙 ");
        BaseResult<AgentPageRespVo<AgentCustomerListRespVo>> result = customerService.poolPage(reqVo);
        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().getTotal());
        assertEquals("麦德龙", capturedKeyword());
    }

    private String capturedKeyword() {
        ArgumentCaptor<CrmOpenPoolQueryReqVo> captor = ArgumentCaptor.forClass(CrmOpenPoolQueryReqVo.class);
        verify(crmOpenPoolService).getOpenPoolList(captor.capture());
        return captor.getValue().getKeyword();
    }

    private static Page<CrmOpenPoolPageVo> pageOf(String customerName) {
        CrmOpenPoolPageVo row = new CrmOpenPoolPageVo();
        row.setCustomerId(1L);
        row.setCustomerName(customerName);
        Page<CrmOpenPoolPageVo> page = new Page<>(1, 20);
        page.setRecords(List.of(row));
        page.setTotal(1);
        return page;
    }
}
