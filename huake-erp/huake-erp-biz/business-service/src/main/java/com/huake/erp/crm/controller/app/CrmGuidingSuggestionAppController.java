package com.huake.erp.crm.controller.app;

import com.huake.erp.crm.service.CrmGuidingSuggestionService;
import com.huake.erp.crm.service.app.CrmGuidingSuggestionAppService;
import com.huake.erp.crm.vo.req.CrmGuidingSuggestionReqVo;
import com.huake.erp.crm.vo.resp.CrmGuidingSuggestionDetailVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * app 指导建议
 *
 * @author heyangyang
 * @since 2024-01-30
 */

@RestController
@Api(tags = "移动端客户指导建议")
@RequestMapping(ApiUrlConstant.CRM_APP + "/guiding/suggestion")
public class CrmGuidingSuggestionAppController {

    @Resource
    private CrmGuidingSuggestionAppService crmGuidingSuggestionAppService;
    @Resource
    private CrmGuidingSuggestionService crmGuidingSuggestionService;

    /**
     * 客户指导建议记录新增
     *
     * @param suggestion 参数
     * @return 返回结果
     */
    @PostMapping("insert")
    @ApiOperation("客户指导建议新增")
    @SysLog(value = "客户指导建议新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated CrmGuidingSuggestionReqVo suggestion) {
        return crmGuidingSuggestionAppService.insert(suggestion);
    }

    /**
     * 根据指导建议id获取记录信息
     *
     * @param suggestionId 指导建议id
     * @return 返回结果
     */
    @GetMapping("/detail/{suggestionId}")
    @ApiOperation("根据记录id获取指导建议信息")
    public BaseResult<CrmGuidingSuggestionDetailVo> edit(@PathVariable("suggestionId") Long suggestionId) {
        return crmGuidingSuggestionAppService.detail(suggestionId);
    }

    /**
     * 客户指导建议-编辑
     *
     * @param suggestion 指导建议
     * @return 返回结果
     */
    @PostMapping("edit")
    @ApiOperation("客户指导建议-编辑")
    @SysLog(value = "客户指导建议-编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Validated({UpdateGroup.class}) CrmGuidingSuggestionReqVo suggestion) {
        return crmGuidingSuggestionAppService.edit(suggestion);
    }

    /**
     * 当前用户是否可以给客户增加指导建议
     *
     * @param customerId 客户id
     * @return 可以指导的分管人集合
     */
    @GetMapping("can/guide")
    @ApiOperation("当前用户是否可以给客户增加指导建议")
    @SysLog(value = "当前用户是否可以给客户增加指导建议", logType = LogEnumType.INSERT)
    public BaseResult<Object> canGuide(Long customerId) {
        return crmGuidingSuggestionAppService.canGuide(customerId);
    }

    @GetMapping("recipient/{customerId}")
    @ApiOperation("获取客户指导建议接收人信息")
    public BaseResult<List<SysUser>> getRecipient(@PathVariable("customerId") Long customerId) {
        return crmGuidingSuggestionService.getRecipient(customerId);
    }

}
