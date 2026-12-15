package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.entity.EdmEmailCampaignSearchVo;
import com.huake.erp.edm.entity.EdmEmailCampaignVo;
import com.huake.erp.edm.service.EdmEmailSendingService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.edm.entity.EdmEmailSending;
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
import javax.validation.Valid;
import java.util.List;
import java.util.Set;

/**
 * 邮件营销活动发送记录表(EdmEmailSending)表控制层
 *
 * @author makejava
 * @since 2024-07-03
 */
@RestController
@Api(tags = "邮件营销活动发送记录表管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "edmEmailSending")
public class EdmEmailSendingController {
    /**
     * 服务对象
     */
    @Resource
    private EdmEmailSendingService edmEmailSendingService;

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "查询邮件营销活动发送记录表详情")
    @SysLog(value = "查询邮件营销活动发送记录表详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmEmailSending> getEdmEmailSendingById(@PathVariable Long id) {
        return edmEmailSendingService.getEdmEmailSendingByIdForCurrentOrg(id);
    }

    @GetMapping("/country/{id}")
    @ApiOperation(value = "查询国家")
    @SysLog(value = "查询国家", logType = LogEnumType.QUERY)
    public BaseResult<Set<String>> getCountry(@PathVariable Long id) {
        return edmEmailSendingService.getCountry(id);
    }

    /**
     * 新增数据
     *
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增邮件营销活动发送记录表")
    @SysLog(value = "新增邮件营销活动发送记录表", logType = LogEnumType.INSERT)
    public BaseResult<EdmEmailSending> insert(@Valid @RequestBody EdmEmailSending edmEmailSending) {
        return edmEmailSendingService.insert(edmEmailSending);
    }

    /**
     * 编辑数据
     *
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改邮件营销活动发送记录表")
    @SysLog(value = "修改邮件营销活动发送记录表", logType = LogEnumType.UPDATE)
    public BaseResult<EdmEmailSending> update(@Validated({UpdateGroup.class}) @RequestBody EdmEmailSending edmEmailSending) {
        return edmEmailSendingService.update(edmEmailSending);
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "分页列表")
    public BaseResult<Page<EdmEmailSending>> getPage(@RequestBody EdmEmailCampaignSearchVo searchVo) {
        return BaseResult.ofSuccess(edmEmailSendingService.getPage(searchVo));
    }

    /**
     * 营销记录
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "sendingList")
    @ApiOperation(value = "营销记录列表")
    public BaseResult<List<EdmEmailCampaignVo>> sendingList(@RequestBody EdmEmailSending searchVo) {
        return edmEmailSendingService.getList(searchVo);
    }

    /**
     * 详细营销记录
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "sendingDetail")
    @ApiOperation(value = "营销记录详情")
    public BaseResult<List<EdmEmailSending>> sendingDetail(@RequestBody EdmEmailSending searchVo) {
        return edmEmailSendingService.getListDetail(searchVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除邮件营销活动发送记录表")
    @SysLog(value = "删除邮件营销活动发送记录表", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return edmEmailSendingService.delete(idList);
    }

}

