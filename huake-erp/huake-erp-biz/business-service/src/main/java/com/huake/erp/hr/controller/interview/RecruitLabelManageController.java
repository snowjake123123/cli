package com.huake.erp.hr.controller.interview;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.interview.RecruitLabelManageService;
import com.huake.erp.hr.vo.req.interview.RecruitLabelManageReqVo;
import com.huake.erp.hr.vo.req.interview.RecruitLabelManageVo;
import com.huake.erp.hr.vo.resp.interview.RecruitLabelManagePageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 人力资源标签信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Api(tags = "人力资源标签信息接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "interview/label")
public class RecruitLabelManageController {

    @Resource
    private RecruitLabelManageService recruitLabelManageService;

    @ApiOperation("新增")
    @PostMapping("/insert")
    public BaseResult<Object> insert(@Validated @RequestBody RecruitLabelManageVo labelVo) {
        return recruitLabelManageService.insert(labelVo);
    }

    @ApiOperation("列表")
    @PostMapping("/page")
    public BaseResult<Page<RecruitLabelManagePageVo>> page(@RequestBody RecruitLabelManageReqVo reqVo) {
        return recruitLabelManageService.findList(reqVo);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return recruitLabelManageService.delete(ids);
    }

    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    public BaseResult<Object> update(@PathVariable("id") Long id, @RequestBody RecruitLabelManageVo labelVo) {
        return recruitLabelManageService.edit(id, labelVo);
    }

    @ApiOperation("启用")
    @PostMapping("/enable")
    public BaseResult<Object> enable(@RequestBody List<Long> ids) {
        return recruitLabelManageService.enable(ids);
    }

    @ApiOperation("禁用")
    @PostMapping("/disable")
    public BaseResult<Object> disable(@RequestBody List<Long> ids) {
        return recruitLabelManageService.disable(ids);
    }

}
