package com.huake.erp.hr.controller.recruit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitOfferTemplate;
import com.huake.erp.hr.service.recruit.RecruitOfferTemplateService;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferTemplateSearchVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitOfferTemplateRespVo;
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
import javax.validation.Valid;

/**
 * offer模板信息表(RecruitOfferTemplate)表控制层
 * @author rex
 * @since 2025-02-27
 */
@RestController
@Api(tags = "offer模板信息表管理")
@RequestMapping(ApiUrlConstant.HR + "template")
public class RecruitOfferTemplateController {

    /**
     * 服务对象
     */
    @Resource
    private RecruitOfferTemplateService recruitOfferTemplateService;

    /**
     * 分页查询offer模板
     *
     * @param param 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "offer模板分页")
    public BaseResult<Page<RecruitOfferTemplateRespVo>> getTemplatePage(@Validated @RequestBody RecruitOfferTemplateSearchVo param) {
        return recruitOfferTemplateService.getTemplatePage(param);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询offer模板信息表详情")
    @SysLog(value = "查询offer模板信息表详情", logType = LogEnumType.QUERY)
    public BaseResult<RecruitOfferTemplateRespVo> getEdmMailTemplateById(@PathVariable Long id) {
        return recruitOfferTemplateService.getOfferTemplateById(id);
    }

    /**
     * 新增offer模板
     *
     * @param param 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增offer模板")
    @SysLog(value = "新增offer模板", logType = LogEnumType.INSERT)
    public BaseResult<RecruitOfferTemplate> insert(@Valid @RequestBody RecruitOfferTemplateRespVo param) {
        return recruitOfferTemplateService.insert(param);
    }

    /**
     * 修改offer模板
     *
     * @param param 实体
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改offer模板")
    @SysLog(value = "修改offer模板", logType = LogEnumType.UPDATE)
    public BaseResult<RecruitOfferTemplate> update(@Validated({UpdateGroup.class}) @RequestBody RecruitOfferTemplateRespVo param) {
        return recruitOfferTemplateService.update(param);
    }

    /**
     * 删除offer模板
     *
     * @param param 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除offer模板信息表")
    @SysLog(value = "删除offer模板信息表", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody RecruitOfferTemplateRespVo param) {
        return recruitOfferTemplateService.delete(param.getIdList());
    }


}


