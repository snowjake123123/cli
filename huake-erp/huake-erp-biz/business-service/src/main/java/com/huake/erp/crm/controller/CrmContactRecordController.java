package com.huake.erp.crm.controller;

import com.huake.erp.crm.service.CrmContactRecordService;
import com.huake.erp.crm.vo.req.CrmContactRecordRedFlagUpsertVo;
import com.huake.erp.crm.vo.req.CrmContactRecordUpsertVo;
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
 * 客户联系记录信息表 服务类
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Api(tags = "客户联系记录")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "contact/record")
public class CrmContactRecordController {

    @Resource
    private CrmContactRecordService crmContactRecordService;

    /**
     * 客户联系记录新增
     *
     * @param upsertVo 参数
     * @return 返回结果
     */
    @PostMapping("insert")
    @ApiOperation("客户联系记录新增")
    @SysLog(value = "客户联系记录新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated CrmContactRecordUpsertVo upsertVo) {
        return crmContactRecordService.insert(upsertVo);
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
    public BaseResult<Object> edit(@RequestBody @Validated({UpdateGroup.class}) CrmContactRecordUpsertVo upsertVo) {
        return crmContactRecordService.edit(upsertVo);
    }
 /**
     * 客户联系记录红旗标志修改
     *
     * @param flagUpsertVo 参数
     * @return 返回结果
     */
    @PostMapping("red/flag")
    @ApiOperation("客户联系记录红旗标志修改")
    @SysLog(value = "客户联系记录红旗标志修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> redFlag(@RequestBody @Validated({UpdateGroup.class}) CrmContactRecordRedFlagUpsertVo flagUpsertVo) {
        return crmContactRecordService.redFlag(flagUpsertVo);
    }

    @PostMapping("belong/{recordId}/customer/{customerId}")
    @ApiOperation("客户联系记录-校验是否属于当前客户")
    public BaseResult<Boolean> validationContactRecord(@PathVariable("recordId") Long recordId, @PathVariable("customerId") Long customerId) {
        return crmContactRecordService.validationContactRecord(recordId, customerId);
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
        return crmContactRecordService.detail(recordId);
    }

}
