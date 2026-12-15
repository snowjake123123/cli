package com.huake.erp.report.controller;

import com.huake.erp.crm.vo.req.CrmOperationStatisticNewReqVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.crm.vo.resp.CustomerStatisticBaseRespVo;
import com.huake.erp.crm.vo.resp.CustomerStatisticRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.CrmOperationStatisticsService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户运营统计
 *
 * @author heyangyang
 * @since 2024-06-27
 */
@Api(tags = "客户运营统计表")
@RequestMapping(ApiUrlConstant.REPORT + ApiUrlConstant.CRM + "operate")
@RestController
public class CrmOperationalStatisticController {

    @Resource
    private CrmOperationStatisticsService crmOperationStatisticsService;

    /**
     * 客户运营统计 用户数据返回
     *
     * @param reqVo 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("获取用户信息")
    @PostMapping("user")
    public BaseResult<List<CrmOperationStatisticVo>> user(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.user(reqVo);
    }

    /**
     * 客户运营统计 用户数据返回
     *
     * @param reqVo 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("获取新客户数据")
    @PostMapping("new/customer")
    public BaseResult<List<CrmOperationStatisticVo>> newCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.newCustomer(reqVo);
    }

    /**
     * 客户运营统计 优化客户数据
     *
     * @param reqVo 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("获取优化客户数据")
    @PostMapping("optimize/customer")
    public BaseResult<List<CrmOperationStatisticVo>> optimizeCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.optimizeCustomer(reqVo);
    }

    /**
     * 客户运营统计 未建潜客数
     *
     * @param reqVo 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("获取未建档客户数据")
    @PostMapping("un/archives/customer")
    public BaseResult<List<CrmOperationStatisticVo>> unArchivesCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.unArchivesCustomer(reqVo);
    }

    /**
     * 未建档客户数
     *
     * @param reqVo 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("未建档潜客数")
    @PostMapping("undocumented/customer")
    public BaseResult<List<CrmOperationStatisticVo>> undocumentedCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.undocumentedCustomer(reqVo);

    }

    /**
     * 获取私海数量
     */
    @ApiOperation("获取私海数量")
    @PostMapping("private/sea/customer")
    public BaseResult<List<CrmOperationStatisticVo>> privateSeaCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.privateSeaCustomer(reqVo);
    }

    /**
     * 获取公海数量
     */
    @ApiOperation("获取公海数量")
    @PostMapping("open/sea/customer")
    public BaseResult<List<CrmOperationStatisticVo>> openSeaCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.openSeaCustomer(reqVo);
    }

    /**
     * 领取/释放/强开客户获取
     */
    @ApiOperation("领取/释放/强开客户获取")
    @PostMapping("operate/customer")
    public BaseResult<List<CrmOperationStatisticVo>> operateCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.operateCustomer(reqVo);
    }

    /**
     * 档案完善率
     */
    @ApiOperation("档案完善率")
    @PostMapping("archives/rate/customer")
    public BaseResult<List<CrmOperationStatisticVo>> archivesRate(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.archivesRate(reqVo);
    }

    /**
     * 跟进客户数（邮件、电话跟进、在线跟进、面谈跟进）
     */
    @ApiOperation("跟进客户数")
    @PostMapping("follow/count/customer")
    public BaseResult<List<CrmOperationStatisticVo>> followCountCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.followCountCustomer(reqVo);
    }

    /**
     * 邮件跟进次数
     */
    @ApiOperation("邮件跟进次数")
    @PostMapping("mail/count/customer")
    public BaseResult<List<CrmOperationStatisticVo>> mailCountCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.mailFollowCount(reqVo);
    }

    /**
     * 联系记录统计数据(电话跟进、在线跟进、面谈跟进)
     */
    @ApiOperation("联系记录统计数据(电话跟进、在线跟进、面谈跟进)")
    @PostMapping("contact/record/customer")
    public BaseResult<List<CrmOperationStatisticVo>> contactRecordCustomer(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.contactRecordCount(reqVo);
    }

    /**
     * 邮件数量获取
     *
     * @param reqVo 请求参数
     * @return 邮件数量
     */
    @ApiOperation("邮件数量获取")
    @PostMapping("mail/count")
    public BaseResult<List<CrmOperationStatisticVo>> mailCount(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.mailCount(reqVo);
    }


    /**
     * 客户统计
     *
     * @param reqVo 请求参数
     * @return 客户统计
     */
    @ApiOperation("客户统计")
    @PostMapping("customer/statistic")
    public BaseResult<CustomerStatisticRespVo> customerStatistic(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.customerStatistic(reqVo);
    }

    /**
     * 客户跟进信息统计
     *
     * @param reqVo 查询条件
     */
    @ApiOperation("客户跟进信息统计")
    @PostMapping("customer/follow/statistic")
    public BaseResult<List<CustomerStatisticBaseRespVo>> customerFollowStatistic(
            @RequestBody CrmOperationStatisticNewReqVo reqVo) {
        return crmOperationStatisticsService.customerFollowStatistic(reqVo);
    }

}
