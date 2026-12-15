package com.huake.erp.crm.controller.app;

import com.huake.erp.crm.service.app.CrmContactRecordAppService;
import com.huake.erp.crm.vo.req.app.CrmContactRecordUpsertAppVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordDetailVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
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

/**
 * 客户联系记录
 *
 * @author heyangyang
 * @since 2024-01-30
 */

@Api(tags = "移动端客户联系记录")
@RestController
@RequestMapping(ApiUrlConstant.CRM_APP + "/contact/record")
public class CrmContactRecordAppController {

    @Resource
    private CrmContactRecordAppService crmContactRecordAppService;

    /**
     * 客户联系记录新增
     *
     * @param upsertVo 参数
     * @return 返回结果
     */
    @PostMapping("insert")
    @ApiOperation("客户联系记录新增")
    @SysLog(value = "客户联系记录新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated CrmContactRecordUpsertAppVo upsertVo) {
        return crmContactRecordAppService.insert(upsertVo);
    }

    /**
     * 客户联系记录修改
     *
     * @param upsertVo 参数
     * @return 返回结果
     */
    @PostMapping("update")
    @ApiOperation("客户联系记录修改")
    @SysLog(value = "客户联系记录修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Validated({UpdateGroup.class}) CrmContactRecordUpsertAppVo upsertVo) {
        return crmContactRecordAppService.edit(upsertVo);
    }

    /**
     * 根据记录id获取记录信息
     *
     * @param recordId 记录id
     * @return 返回结果
     */
    @GetMapping("/detail/{recordId}")
    @ApiOperation("根据记录id获取客户联系记录信息")
    public BaseResult<CrmContactRecordDetailVo> edit(@PathVariable("recordId") Long recordId) {
        return crmContactRecordAppService.detail(recordId);
    }

}
