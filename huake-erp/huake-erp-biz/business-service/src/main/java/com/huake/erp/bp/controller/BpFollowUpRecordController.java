package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpChargeUserService;
import com.huake.erp.bp.service.BpContactRecordService;
import com.huake.erp.bp.service.BpMailRecordService;
import com.huake.erp.bp.vo.req.BpContactRecordVo;
import com.huake.erp.bp.vo.req.BpFollowUpRdDelExtVo;
import com.huake.erp.bp.vo.req.BpFollowUpRdDelReqVo;
import com.huake.erp.bp.vo.req.BpFollowUpRecordReqVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 业务伙伴联系记录信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-04
 */
@Api(tags = "业务伙伴联系记录信息接口")
@RestController
@RequestMapping(ApiUrlConstant.BP + "contact/record")
public class BpFollowUpRecordController {

    @Resource
    private BpContactRecordService contactRecordService;
    @Resource
    private BpMailRecordService mailRecordService;
    @Resource
    private BpChargeUserService chargeUserService;

    /**
     * 新增业务伙伴联系记录
     *
     * @param recordVo 联系记录信息实体类
     * @return 是否成功
     */
    @ApiOperation("新增业务伙伴联系记录")
    @PostMapping("/insert")
    @SysLog(value = "新增业务伙伴联系记录", logType = LogEnumType.INSERT)
    public BaseResult<String> insert(@RequestBody BpContactRecordVo recordVo) {
        return contactRecordService.insert(recordVo);
    }

    /**
     * 删除业务伙伴联系/邮箱记录
     *
     * @param reqVo 删除参数实体类
     * @return 是否成功
     */
    @ApiOperation("删除业务伙伴联系/邮箱记录")
    @PostMapping("/delete/all")
    @SysLog(value = "删除业务伙伴联系记录", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@Validated @RequestBody BpFollowUpRdDelReqVo reqVo) {
        return contactRecordService.delete(reqVo);
    }

    /**
     * 修改业务伙伴联系记录
     *
     * @param id       联系记录id
     * @param recordVo 联系记录信息实体类
     * @return 是否成功
     */
    @ApiOperation("修改业务伙伴联系记录")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改业务伙伴联系记录", logType = LogEnumType.UPDATE)
    public BaseResult<String> update(@PathVariable("id") Long id, @RequestBody BpContactRecordVo recordVo) {
        return contactRecordService.edit(id, recordVo);
    }

    @PostMapping("belong/{recordId}/bp/{objId}")
    @ApiOperation("业务伙伴联系记录-校验是否属于当前业务伙伴")
    public BaseResult<Boolean> validationContactRecord(@PathVariable("recordId") Long recordId, @PathVariable("objId") Long objId) {
        return contactRecordService.validationContactRecord(recordId, objId);
    }

    /**
     * 查询联系记录/邮件详情
     *
     * @param extVo 联系记录/邮件
     * @return 联系记录/邮件 详情
     */
    @ApiOperation("查询联系记录/邮件详情(recordType:记录类型；1：邮件记录，2：联系记录)")
    @PostMapping("/get")
    public BaseResult<Object> findById(@RequestBody BpFollowUpRdDelExtVo extVo) {
        return contactRecordService.findById(extVo);
    }

    /**
     * 分页查询全部跟进记录列表
     *
     * @param reqVo 查询参数
     * @return 跟进记录列表
     */
    @ApiOperation("分页查询全部跟进记录列表")
    @PostMapping("/list/all")
    public BaseResult<Page<BpFollowUpRecordRespVo>> findRecordList(@Validated
                                                                   @RequestBody BpFollowUpRecordReqVo reqVo) {
        return mailRecordService.findRecordList(reqVo);
    }

    /**
     * 根据供货商/承运商/服务商id获取全部分管人（包含已删除）
     *
     * @param id 供货商id
     * @return 全部分管人信息
     */
    @ApiOperation("根据供货商/承运商/服务商id获取全部分管人（包含已删除）")
    @GetMapping("/get/charge/{id}")
    public BaseResult<List<BpChargeUserRespVo>> getChargeUserList(@PathVariable("id") Long id,
                                                                  @RequestParam("objType") Integer objType) {
        return chargeUserService.getChargeUserList(id, objType);
    }


}
