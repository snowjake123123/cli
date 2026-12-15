package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.api.dto.SaveBatchMailBrandOrgDto;
import com.huake.erp.mail.entity.MailBrand;
import com.huake.erp.mail.service.MailBrandService;
import com.huake.erp.mail.vo.MailBrandVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.PageVO;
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
 * 邮箱品牌信息表(MailBrand)表控制层
 *
 * @author sunxk
 * @since 2023-02-03
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "brand")
@Api(tags = "邮箱品牌")
public class MailBrandController {

    @Resource
    private MailBrandService mailBrandService;

    /**
     * 分页查询
     *
     * @param pageVO 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "邮箱品牌分页列表")
    public BaseResult<Page<MailBrandVo>> getPage(@RequestBody PageVO pageVO) {
        return this.mailBrandService.getPage(pageVO);
    }

    /**
     * 列表查询
     *
     * @param keywordVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "邮箱品牌列表")
    public BaseResult<List<MailBrandVo>> getList(@RequestBody KeywordVo keywordVo) {
        return this.mailBrandService.getList(keywordVo);
    }


    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "邮箱品牌详情")
    public BaseResult<MailBrandVo> queryById(@PathVariable("id") Long id) {
        return this.mailBrandService.queryById(id);
    }

    /**
     * 根据品牌ID获取邮件品牌信息
     *
     * @param brandId 品牌ID
     * @return 邮件品牌信息
     */
    @GetMapping({"getMailBrandVo", "getMailBrand"})
    @ApiOperation(value = "根据品牌ID获取邮件品牌信息")
    @IgnoreAuth
    public BaseResult<MailBrandVo> getMailBrandVo(@RequestParam("brandId") Long brandId) {
        return this.mailBrandService.queryById(brandId);
    }

    /**
     * 新增邮箱品牌
     *
     * @param mailBrand 实体
     * @return 新增结果
     */
    @PostMapping("add")
    @ApiOperation(value = "新增邮箱品牌")
    @SysLog(value = "新增邮箱品牌", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@Validated @RequestBody MailBrand mailBrand) {
        return this.mailBrandService.insert(mailBrand);
    }

    /**
     * 编辑邮箱品牌
     *
     * @param mailBrand 实体
     * @return 编辑结果
     */
    @PostMapping("edit")
    @ApiOperation(value = "编辑邮箱品牌")
    @SysLog(value = "编辑邮箱品牌", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody MailBrand mailBrand) {
        return this.mailBrandService.update(mailBrand);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除邮箱品牌")
    @SysLog(value = "删除邮箱品牌", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteById(@RequestBody List<Long> idList) {
        return this.mailBrandService.deleteByIds(idList);
    }


    /**
     * 设置默认邮箱
     *
     * @param id 主键
     * @return 是否成功
     */
    @PostMapping(value = "default/{id}")
    @ApiOperation(value = "设置默认邮箱")
    @SysLog(value = "设置默认邮箱", logType = LogEnumType.UPDATE)
    public BaseResult<Object> setDefault(@PathVariable("id") Long id) {
        return this.mailBrandService.setDefault(id);
    }

    /**
     * 批量保存邮箱品牌
     *
     * @param reqDto 请求参数
     * @return 保存结果
     */
    @PostMapping("saveBatchMailBrandOrg")
    @ApiOperation(value = "批量保存邮箱品牌")
    public BaseResult<Integer> saveBatchMailBrandOrg(@RequestBody SaveBatchMailBrandOrgDto reqDto) {
        return BaseResult.ofSuccess(mailBrandService.saveBatchMailBrandOrg(reqDto));
    }

}

