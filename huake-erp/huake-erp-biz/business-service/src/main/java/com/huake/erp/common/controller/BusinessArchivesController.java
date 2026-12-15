package com.huake.erp.common.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.business.vo.req.CommonArchiveReqVo;
import com.huake.erp.business.vo.resp.CommonArchiveInfo;
import com.huake.erp.common.service.BusinessArchivesService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.SysCountryTimeZoneVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Set;

/**
 * 业务档案公用类
 *
 * @author xiaokang
 * @since 2024-03-28
 */
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "archives")
@Api(tags = "业务档案公用类")
public class BusinessArchivesController {


    @Resource
    private BusinessArchivesService businessArchivesService;

    /**
     * 设置档案分管人信息
     *
     * @param mailArchiveInfoSet 邮件档案信息集合
     */
    @PostMapping(value = "updateArchivesCharge")
    @ApiOperation(value = "设置档案分管人信息")
    public BaseResult<Collection<MailArchiveInfo>> setArchivesCharge(@RequestBody Collection<MailArchiveInfo> mailArchiveInfoSet) {
        businessArchivesService.setArchivesCharge(mailArchiveInfoSet);
        return BaseResult.ofSuccess(mailArchiveInfoSet);
    }

    /**
     * 根据档案类型分页查询档案信息
     *
     * @param archiveReqVo 档案信息 分页查询参数
     */
    @PostMapping(value = "page/byType")
    @ApiOperation(value = "根据档案类型分页查询档案信息")
    public BaseResult<Page<CommonArchiveInfo>> getArchivesByType(@RequestBody CommonArchiveReqVo archiveReqVo) {
        return BaseResult.ofSuccess(businessArchivesService.getArchivesByType(archiveReqVo));
    }

    /**
     * 判断收件箱邮件发件人或回复地址是否可以建档
     *
     * @param mailId 收件箱邮件id
     * @return 是否可以建档
     */
    @PostMapping(value = "canBeArchive/{mailId}")
    @ApiOperation(value = "判断收件箱邮件发件人或回复地址是否可以建档")
    public BaseResult<Boolean> canBeArchive(@PathVariable(name = "mailId") Long mailId) {
        return businessArchivesService.canBeArchive(mailId);
    }


    /**
     * 发送邮件时根据收件人地址判断所在时区 如果是多个收件人的话按客户、供应商、承运商、服务商优先级排序
     *
     * @param mailAddressList 收件人地址
     * @return 时区
     */
    @PostMapping(value = "getTimeZone")
    @ApiOperation(value = "发送邮件时根据收件人地址判断所在时区")
    public BaseResult<SysCountryTimeZoneVo> getTimeZone(@RequestBody Set<String> mailAddressList) {
        return businessArchivesService.getTimeZone(mailAddressList);
    }


    /**
     * 通过建档id和类型获取所在时区和国家
     *
     * @param archiveId   建档id
     * @param archiveType 建档类型
     * @return 时区
     */
    @PostMapping(value = "timezone/{archiveId}")
    @ApiOperation(value = "通过建档id和类型获取所在时区和国家")
    public BaseResult<SysCountryTimeZoneVo> getArchiveTimeZone(@PathVariable("archiveId") Long archiveId, @RequestParam("archiveType") String archiveType) {
        return businessArchivesService.getArchiveTimeZone(archiveId, archiveType);
    }


}

