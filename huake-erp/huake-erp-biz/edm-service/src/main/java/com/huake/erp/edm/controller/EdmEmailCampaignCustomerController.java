package com.huake.erp.edm.controller;

import com.huake.erp.edm.service.EdmEmailCampaignCustomerService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.edm.entity.EdmEmailCampaignCustomer;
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

/**
 * 邮件营销活动客群表(EdmEmailCampaignCustomer)表控制层
 *
 * @author makejava
 * @since 2024-07-03
 */
@RestController
@Api(tags = "邮件营销活动客群表管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "edmEmailCampaignCustomer")
public class EdmEmailCampaignCustomerController {
    /**
     * 服务对象
     */
    @Resource
    private EdmEmailCampaignCustomerService edmEmailCampaignCustomerService;

    /**
     * 列表查询
     *
     * @param edmEmailCampaignCustomer 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询邮件营销活动客群表列表")
    @SysLog(value = "查询邮件营销活动客群表列表", logType = LogEnumType.QUERY)
    public BaseResult<List<EdmEmailCampaignCustomer>> getEdmEmailCampaignCustomerList(@RequestBody EdmEmailCampaignCustomer edmEmailCampaignCustomer) {
        return edmEmailCampaignCustomerService.getEdmEmailCampaignCustomerByList(edmEmailCampaignCustomer);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "查询邮件营销活动客群表详情")
    @SysLog(value = "查询邮件营销活动客群表详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmEmailCampaignCustomer> getEdmEmailCampaignCustomerById(@PathVariable Long id) {
        return edmEmailCampaignCustomerService.getEdmEmailCampaignCustomerById(id);
    }

    /**
     * 新增数据
     *
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增邮件营销活动客群表")
    @SysLog(value = "新增邮件营销活动客群表", logType = LogEnumType.INSERT)
    public BaseResult<EdmEmailCampaignCustomer> insert(@Valid @RequestBody EdmEmailCampaignCustomer edmEmailCampaignCustomer) {
        return edmEmailCampaignCustomerService.insert(edmEmailCampaignCustomer);
    }

    /**
     * 编辑数据
     *
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改邮件营销活动客群表")
    @SysLog(value = "修改邮件营销活动客群表", logType = LogEnumType.UPDATE)
    public BaseResult<EdmEmailCampaignCustomer> update(@Validated({UpdateGroup.class}) @RequestBody EdmEmailCampaignCustomer edmEmailCampaignCustomer) {
        return edmEmailCampaignCustomerService.update(edmEmailCampaignCustomer);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除邮件营销活动客群表")
    @SysLog(value = "删除邮件营销活动客群表", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return edmEmailCampaignCustomerService.delete(idList);
    }

}

