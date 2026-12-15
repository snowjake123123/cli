package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmComment;
import com.huake.erp.crm.service.CrmCommentService;
import com.huake.erp.crm.vo.req.CrmCommentAddVo;
import com.huake.erp.crm.vo.req.CrmCommentEditVo;
import com.huake.erp.crm.vo.req.CrmCommentReqVo;
import com.huake.erp.crm.vo.resp.CrmCommentPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
 * 客户点评相关信息控制层
 *
 * @author code-y
 * @since 2022-11-29
 */
@Api(tags = "客户点评相关信息管理")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "comment")
public class CrmCommentController {

    @Resource
    private CrmCommentService crmCommentService;


    /**
     * 新增客户点评相关信息
     *
     * @param crmCommentAddVo 新增对象
     * @return 是否成功
     */
    @ApiOperation("新增客户点评相关信息")
    @PostMapping("/insert")
    @SysLog(value = "新增客户点评相关信息", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody CrmCommentAddVo crmCommentAddVo) {
        return crmCommentService.save(crmCommentAddVo);
    }

    /**
     * 删除客户点评相关信息(仅可删除当前登录用户的评论)
     *
     * @param id 点评id
     * @return 是否成功
     */
    @ApiOperation("删除客户点评相关信息(物理删除)")
    @PostMapping("/delete/{id}")
    @SysLog(value = "删除客户点评相关信息(物理删除)", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@PathVariable("id") String id) {
        return crmCommentService.delete(id);
    }

    /**
     * 根据客户ids批量删除相关点评
     *
     * @param customerIds 客户ids
     * @return 是否成功
     */
    @ApiOperation("根据客户id删除相关点评")
    @PostMapping("/drop")
    @SysLog(value = "根据客户id删除相关点评", logType = LogEnumType.DEL)
    public BaseResult<String> deleteByCustomerId(@RequestBody List<Long> customerIds) {
        return crmCommentService.deleteByCustomerId(customerIds);
    }

    /**
     * 修改客户点评相关内容(仅可修改当前登录用户的评论)
     *
     * @param id               点评id
     * @param crmCommentEditVo 修改参数对象
     * @return 修改后的评论
     */
    @ApiOperation("修改客户点评相关内容")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改客户点评相关内容", logType = LogEnumType.UPDATE)
    public BaseResult<CrmComment> update(@PathVariable("id") String id,
                                         @RequestBody CrmCommentEditVo crmCommentEditVo) {
        return crmCommentService.update(id, crmCommentEditVo);
    }

    /**
     * 分页查询客户点评相关内容列表
     *
     * @param crmCommentReqVo 查询参数对象
     * @return 客户点评相关内容列表
     */
    @ApiOperation("分页查询客户点评相关内容列表")
    @PostMapping("/page")
    public BaseResult<Page<CrmCommentPageVo>> page(@RequestBody CrmCommentReqVo crmCommentReqVo) {
        return crmCommentService.page(crmCommentReqVo);
    }

    /**
     * 查询全部客户点评相关信息列表
     *
     * @param crmCommentReqVo 查询参数对象
     * @return 客户点评相关内容列表
     */
    @ApiOperation("查询全部客户点评相关信息列表")
    @PostMapping("/findAll")
    public BaseResult<List<CrmCommentPageVo>> findAll(@RequestBody CrmCommentReqVo crmCommentReqVo) {
        return crmCommentService.findAll(crmCommentReqVo);
    }

    /**
     * 根据id查询点评信息
     *
     * @param id 点评id
     * @return 点评信息
     */
    @ApiOperation("根据id查询点评信息")
    @GetMapping("/get/{id}")
    public BaseResult<CrmCommentPageVo> findById(@PathVariable("id") String id) {
        return crmCommentService.findById(id);
    }

}
